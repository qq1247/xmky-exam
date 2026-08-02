package com.wcpdoc.exam.api.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.wcpdoc.base.entity.User;
import com.wcpdoc.base.service.BaseCacheService;
import com.wcpdoc.base.service.ProgressBarService;
import com.wcpdoc.base.service.UserService;
import com.wcpdoc.base.util.CurLoginUserUtil;
import com.wcpdoc.core.context.UserContext;
import com.wcpdoc.core.controller.BaseController;
import com.wcpdoc.core.entity.LoginUser;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.core.entity.PageResult;
import com.wcpdoc.core.entity.PageResultEx;
import com.wcpdoc.core.exception.MyException;
import com.wcpdoc.core.util.CollectionUtil;
import com.wcpdoc.core.util.SpringUtil;
import com.wcpdoc.core.util.ValidateUtil;
import com.wcpdoc.exam.core.entity.Exam;
import com.wcpdoc.exam.core.entity.ExamRule;
import com.wcpdoc.exam.core.entity.MyMark;
import com.wcpdoc.exam.core.entity.Question;
import com.wcpdoc.exam.core.entity.QuestionOption;
import com.wcpdoc.exam.core.entity.ex.ExamInfo;
import com.wcpdoc.exam.core.entity.ex.ExamQuestionEx;
import com.wcpdoc.exam.core.service.ExamCacheService;
import com.wcpdoc.exam.core.service.ExamQuestionService;
import com.wcpdoc.exam.core.service.ExamRuleService;
import com.wcpdoc.exam.core.service.ExamService;
import com.wcpdoc.exam.core.service.MyMarkService;
import com.wcpdoc.exam.core.service.QuestionService;
import com.wcpdoc.exam.core.util.ExamUtil;
import com.wcpdoc.exam.core.util.QuestionUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 考试控制层
 * 
 * v1.0 zhanghc 2017-06-11 09:13:23
 */
@RestController
@RequestMapping("/api/exam")
@RequiredArgsConstructor
@Slf4j
public class ApiExamController extends BaseController {
	private final ExamService examService;
	private final ExamCacheService examCacheService;
	private final ExamQuestionService examQuestionService;
	private final ExamRuleService examRuleService;
	private final MyMarkService myMarkService;
	private final BaseCacheService baseCacheService;
	private final ProgressBarService progressBarService;
	private final UserService userService;
	private final QuestionService questionService;

	/**
	 * 考试列表
	 * 
	 * v1.0 zhanghc 2018年10月25日下午9:23:06
	 * 
	 * @return PageResult
	 */
	@RequestMapping("/listpage")
	public PageResult listpage(PageIn pageIn) {
		try {
			if (CurLoginUserUtil.isAdmin()) {// 管理员看所有

			} else if (CurLoginUserUtil.isSubAdmin()) {// 子管理员看自己
				pageIn.addParm("subAdminUserId", getCurUser().getId());
			} else if (CurLoginUserUtil.isMarkUser()) {// 阅卷用户看（管理或子管理）分配的
				pageIn.addParm("markUserId", getCurUser().getId());
			} else if (CurLoginUserUtil.isExamUser()) {// 考试用户没有权限
				throw new MyException("无权限");
			}

			PageOut pageOut = examService.getListpage(pageIn);
			for (Map<String, Object> map : pageOut.getList()) {
				if (map.get("sxes") == null) {
					map.put("sxes", new Integer[0]);
				} else {
					map.put("sxes", ((String) map.get("sxes")).split(","));
				}
			}
			return PageResultEx.ok().data(pageOut);
		} catch (Exception e) {
			log.error("考试列表错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试发布
	 * 
	 * v1.0 zhanghc 2018年11月24日上午9:13:22
	 * 
	 * @param examInfo 考试信息（json）
	 * @return PageResult
	 */
	@RequestMapping("/publish")
	public PageResult publish(@RequestBody ExamInfo examInfo) {
		try {
			ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder
					.getRequestAttributes();
			RequestContextHolder.setRequestAttributes(requestAttributes, true);// 子线程共享请求属性

			String processBarId = UUID.randomUUID().toString().replaceAll("-", "");
			progressBarService.setProgressBar(processBarId, 0.0, 1.0, HttpStatus.OK.value(), "发布开始", null);// 放在前面，可能的问题为下面的线程执行慢，没有进度数据，前端显示空

			{
				Set<Integer> userIds = new HashSet<>();// 合并用户
				if (ValidateUtil.isValid(examInfo.getUserIds())) {
					userIds.addAll(examInfo.getUserIds());
				}
				if (ValidateUtil.isValid(examInfo.getOrgIds())) {
					examInfo.getOrgIds().stream().forEach(orgId -> {
						userIds.addAll(userService.getList(orgId).stream().filter(user -> user.getState() == 1)
								.map(User::getId).collect(Collectors.toSet()));
					});
				}
				examInfo.setUserIds(new ArrayList<>(userIds));
			}

			Double processLen = (5 + examInfo.getUserIds().size()) * 1.0;// 校验前数据处理+1，校验数据+1，保存考试+1，保存试卷+1，在业务层完成+1（事务内完成100%可能页面没刷新到），考试用户数量+(userNum+org.userNum)交集
			LoginUser loginUser = getCurUser();
			new Thread(new Runnable() {
				public void run() {
					UserContext.set(loginUser);// 子线程不走springboot拦截器，人工模拟拦截器，线程上绑定当前登录信息
					try {
						SpringUtil.getBean(ExamService.class).publish(examInfo, processBarId);
						progressBarService.setProgressBar(processBarId, processLen, processLen, HttpStatus.OK.value(),
								"发布成功", examInfo.getId());// 放在业务层最后一行，进度已经100%，数据还没有完全插入，这时查询数据库时为空
					} catch (Exception e) {
						progressBarService.setProgressBar(processBarId, 99.0, 100.0,
								HttpStatus.INTERNAL_SERVER_ERROR.value(), e.getMessage(), null);
						if (e instanceof MyException) {
							log.error("发布考试错误：{}", e.getMessage());
						} else {
							log.error("发布考试错误：", e);
						}
						UserContext.remove();
					}
				}
			}).start();

			return PageResultEx.ok().data(processBarId);
		} catch (MyException e) {
			log.error("发布考试错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("发布考试错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试试卷
	 * 
	 * v1.0 zhanghc 2022年10月25日下午3:30:55
	 * 
	 * @param id
	 * @return PageResult
	 */
	@RequestMapping("/paper")
	public PageResult paper(Integer id) {
		try {
			Exam exam = examCacheService.getExam(id);
			if (!(CurLoginUserUtil.isSelf(exam.getCreateUserId()) || CurLoginUserUtil.isAdmin())) {
				throw new MyException("无操作权限");
			}

			List<Map<String, Object>> examQuestions = new ArrayList<>();
			List<Map<String, Object>> examRules = new ArrayList<>();
			if (exam.getGenType() == 1) {// 人工组卷
				examQuestionService.getList(id).stream()//
						.forEach(_examQuestion -> {
							Map<String, Object> examQuestion = new HashMap<>();
							examQuestion.put("type", _examQuestion.getType());
							if (_examQuestion.getType() == 1) {
								examQuestion.put("chapterName", _examQuestion.getChapterName());
								examQuestion.put("chapterTxt", _examQuestion.getChapterTxt());
							} else {
								Question _question = examCacheService.getQuestion(_examQuestion.getQuestionId());
								examQuestion.put("questionId", _question.getId());
								examQuestion.put("questionType", _question.getType());
								examQuestion.put("markType", _question.getMarkType());
								examQuestion.put("title", _question.getTitle());
								examQuestion.put("imgFileIds", _question.getImgFileIds());
								examQuestion.put("videoFileId", _question.getVideoFileId());
								examQuestion.put("markOptions", _examQuestion.getMarkOptions());
								examQuestion.put("score", _examQuestion.getScore());
								examQuestion.put("scores", _examQuestion.getScores());
								examQuestion.put("analysis", _question.getAnalysis());

								List<String> _options = new ArrayList<>();
								if (QuestionUtil.hasSingleChoice(_question)
										|| QuestionUtil.hasMultipleChoice(_question)) {// 如果是单选或多选，添加选项字段
									examCacheService.getQuestionOptionList(_question.getId())//
											.forEach(questionOption -> _options.add(questionOption.getOptions()));
									examQuestion.put("options", _options);
								}

								List<Object> _answers = new ArrayList<>();
								examCacheService.getQuestionAnswerList(_question.getId())//
										.forEach(answer -> {
											if (QuestionUtil.hasSingleChoice(_question)
													|| QuestionUtil.hasJudge(_question)
													|| (QuestionUtil.hasQA(_question)
															&& QuestionUtil.hasSubjective(_question))) {
												_answers.add(answer.getAnswer());
											} else if (QuestionUtil.hasMultipleChoice(_question)) {
												Collections.addAll(_answers, answer.getAnswer().split(","));
											} else if (QuestionUtil.hasFillBlank(_question)
													|| (QuestionUtil.hasQA(_question)
															&& QuestionUtil.hasObjective(_question))) {
												_answers.add(answer.getAnswer());
											}
										});

								examQuestion.put("answers", _answers);
							}
							examQuestions.add(examQuestion);
						});
			} else if (exam.getGenType() == 2) {// 随机组卷
				examRuleService.getList(id)//
						.forEach(_examRule -> {
							Map<String, Object> examRule = new HashMap<>();
							examRule.put("type", _examRule.getType());
							if (_examRule.getType() == 1) {
								examRule.put("chapterName", _examRule.getChapterName());
								examRule.put("chapterTxt", _examRule.getChapterTxt());
							} else {
								examRule.put("questionBankId", _examRule.getQuestionBankId());
								examRule.put("questionType", _examRule.getQuestionType());
								examRule.put("markType", _examRule.getMarkType());
								examRule.put("markOptions", _examRule.getMarkOptions());
								examRule.put("num", _examRule.getNum());
								examRule.put("score", _examRule.getScore());
								examRule.put("scores", _examRule.getQuestionType() == 2 ? _examRule.getScores() : null);// 客观填空等不需要页面处理
							}
							examRules.add(examRule);
						});
			}

			return PageResultEx.ok()//
					.addAttr("id", exam.getId())//
					.addAttr("name", exam.getName())//
					.addAttr("paperName", exam.getPaperName())//
					.addAttr("markType", exam.getMarkType())// 前端考试回显的时候，根据阅卷类型来判断是否回显阅卷时间
					.addAttr("startTime", exam.getStartTime())//
					.addAttr("endTime", exam.getEndTime())//
					.addAttr("markStartTime", exam.getMarkStartTime())//
					.addAttr("markEndTime", exam.getMarkEndTime())//
					.addAttr("genType", exam.getGenType())//
					.addAttr("showType", exam.getShowType())//
					.addAttr("loginType", exam.getLoginType())//
					.addAttr("passScore", exam.getPassScore())//
					.addAttr("anonState", exam.getAnonState())//
					.addAttr("scoreState", exam.getScoreState())//
					.addAttr("rankState", exam.getRankState())//
					.addAttr("sxes", exam.getSxes())//
					.addAttr("state", exam.getState())//
					.addAttr("examQuestions", examQuestions)//
					.addAttr("examRules", examRules)//
					.addAttr("limitMinute", exam.getLimitMinute())//
					.addAttr("retakeNum", exam.getRetakeNum())//
			;
		} catch (MyException e) {
			log.error("考试获取错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("考试获取错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 试卷预览（模拟发卷，不保存数据）
	 * 
	 * v1.0 zhanghc 2026年8月2日下午3:00:00
	 * 
	 * @param examInfo 考试信息（json）
	 * @return PageResult
	 */
	@RequestMapping("/preview-paper")
	public PageResult previewPaper(@RequestBody ExamInfo examInfo) {
		try {
			if (!(CurLoginUserUtil.isAdmin() || CurLoginUserUtil.isSubAdmin())) {
				throw new MyException("无操作权限");
			}

			List<Map<String, Object>> examQuestions = new ArrayList<>();
			if (examInfo.getGenType() == 1) {// 人工组卷
				List<Map<String, Object>> shuffleCacheList = new ArrayList<>();// 乱序缓存列表，用于试题乱序
				List<Integer> shuffleIndexList = new ArrayList<>();// 试题乱序位置索引缓存
				for (int i = 0; i < examInfo.getExamQuestions().size(); i++) {
					ExamQuestionEx examQuestion = examInfo.getExamQuestions().get(i);
					Map<String, Object> questionMap = new HashMap<>();
					questionMap.put("type", examQuestion.getType());
					if (examQuestion.getType() == 1) {// 章节
						questionMap.put("chapterName", examQuestion.getChapterName());
						questionMap.put("chapterTxt", examQuestion.getChapterTxt());
					} else {// 试题
						Question _question = examCacheService.getQuestion(examQuestion.getQuestionId());
						questionMap.put("questionId", _question.getId());
						questionMap.put("questionType", _question.getType());
						questionMap.put("markType", _question.getMarkType());
						questionMap.put("title", _question.getTitle());
						questionMap.put("imgFileIds", _question.getImgFileIds());
						questionMap.put("videoFileId", _question.getVideoFileId());
						questionMap.put("markOptions", examQuestion.getMarkOptions());
						questionMap.put("score", examQuestion.getScore());
						questionMap.put("scores", examQuestion.getScores());
						questionMap.put("analysis", _question.getAnalysis());

						if (QuestionUtil.hasSingleChoice(_question)
								|| QuestionUtil.hasMultipleChoice(_question)) {// 如果是单选或多选，添加选项字段
							List<QuestionOption> questionOptionList = examCacheService
									.getQuestionOptionList(_question.getId());// A,B,C,D
							List<String> _options = new ArrayList<>();
							List<Integer> optionsNo = null;
							if (ExamUtil.hasOptionRand(examInfo)) {// 如果是选项乱序
								optionsNo = shuffleNums(1, questionOptionList.size());// D,B,A,C
								for (int optionNo : optionsNo) {
									_options.add(questionOptionList.get(optionNo - 1).getOptions());
								}
							} else {
								questionOptionList//
										.forEach(questionOption -> _options.add(questionOption.getOptions()));
							}
							questionMap.put("options", _options);

							List<Object> _answers = new ArrayList<>();
							Map<String, String> optionsNoCache = optionsNoCache(optionsNo);// 选项乱序答案映射
							examCacheService.getQuestionAnswerList(_question.getId())//
									.forEach(answer -> {
										if (QuestionUtil.hasSingleChoice(_question)) {
											_answers.add(optionsNoCache != null
													? optionsNoCache.get(answer.getAnswer())
													: answer.getAnswer());
										} else {// 多选
											for (String _answer : answer.getAnswer().split(",")) {
												_answers.add(optionsNoCache != null
														? optionsNoCache.get(_answer)
														: _answer);
											}
										}
									});
							questionMap.put("answers", _answers);
						} else {// 非单选多选试题
							List<Object> _answers = new ArrayList<>();
							examCacheService.getQuestionAnswerList(_question.getId())//
									.forEach(answer -> {
										if (QuestionUtil.hasJudge(_question)
												|| (QuestionUtil.hasQA(_question)
														&& QuestionUtil.hasSubjective(_question))) {
											_answers.add(answer.getAnswer());
										} else if (QuestionUtil.hasFillBlank(_question)
												|| (QuestionUtil.hasQA(_question)
														&& QuestionUtil.hasObjective(_question))) {
											_answers.add(answer.getAnswer());
										}
									});
							questionMap.put("answers", _answers);
						}
					}
					examQuestions.add(questionMap);

					if (ExamUtil.hasQuestionRand(examInfo)) {// 如果是试题乱序（章节不能乱序；试题不能跨章节乱序）
						if (examQuestion.getType() == 2) {// 试题加入乱序缓存
							shuffleCacheList.add(questionMap);
							shuffleIndexList.add(examQuestions.size() - 1);// 记录试题在examQuestions中的位置
						}
						if (examQuestion.getType() == 1 || i >= examInfo.getExamQuestions().size() - 1) {// 如果是章节或最后一道题，乱序已经缓存的试题
							Collections.shuffle(shuffleCacheList);
							for (int j = 0; j < shuffleIndexList.size(); j++) {// 把乱序后的试题放回原位置，实现试题顺序乱序
								examQuestions.set(shuffleIndexList.get(j), shuffleCacheList.get(j));
							}
							shuffleCacheList.clear();
							shuffleIndexList.clear();
						}
					}
				}

				int no = 1;
				for (Map<String, Object> questionMap : examQuestions) {// 按最终顺序依次分配题号
					if ((Integer) questionMap.get("type") == 2) {
						questionMap.put("no", no++);
					}
				}
			} else if (examInfo.getGenType() == 2) {// 随机组卷，模拟抽题（参考publishUser逻辑，不保存数据）
				Map<Integer, List<Question>> questionListCache = new HashMap<>();
				examInfo.getExamRules().stream()//
						.filter(examRule -> examRule.getType() == 2)// 提取需要的题库
						.map(ExamRule::getQuestionBankId)// 题库ID
						.collect(Collectors.toSet()).stream()// 去重
						.forEach(questionBankId -> questionListCache.put(questionBankId,
								questionService.getList(questionBankId)));// 把题库缓存起来，用于模拟随机抽题

				Set<Question> questionOfUsed = new HashSet<>();
				int no = 1;
				for (ExamRule examRule : examInfo.getExamRules()) {
					Map<String, Object> questionMap = new HashMap<>();
					if (examRule.getType() == 1) {// 章节
						questionMap.put("type", 1);
						questionMap.put("chapterName", examRule.getChapterName());
						questionMap.put("chapterTxt", examRule.getChapterTxt());
						examQuestions.add(questionMap);
					} else {// 规则，按规则随机抽题
						List<Question> questionList = questionListCache.get(examRule.getQuestionBankId());
						Collections.shuffle(questionList);// 从当前规则中随机抽题（乱序模拟随机）
						Integer ruleRemainNum = examRule.getNum();// 该规则试题数量，找到一个数量减一
						for (Question question : questionList) {
							if (ruleRemainNum <= 0) {// 满足规则，处理下一个规则
								break;
							}
							if (questionOfUsed.contains(question)) {// 已经使用过的试题就不能再用，继续找下一个
								continue;
							}
							if (examRule.getQuestionType() != question.getType() // 当前试题不符合当前抽题规则，继续找下一个
									|| examRule.getMarkType() != question.getMarkType()) {
								continue;
							}

							Map<String, Object> _questionMap = new HashMap<>();
							_questionMap.put("type", 2);
							_questionMap.put("no", no++);
							_questionMap.put("questionId", question.getId());
							_questionMap.put("questionType", question.getType());
							_questionMap.put("markType", question.getMarkType());
							_questionMap.put("title", question.getTitle());
							_questionMap.put("imgFileIds", question.getImgFileIds());
							_questionMap.put("videoFileId", question.getVideoFileId());
							_questionMap.put("markOptions", examRule.getMarkOptions());
							_questionMap.put("score", examRule.getScore());
							_questionMap.put("scores", QuestionUtil.hasMultipleChoice(question)
									? java.util.stream.Stream.of(examRule.getScores()).collect(Collectors.toList())
									: null);
							_questionMap.put("analysis", question.getAnalysis());

							List<String> _options = new ArrayList<>();
							if (QuestionUtil.hasSingleChoice(question)
									|| QuestionUtil.hasMultipleChoice(question)) {// 如果是单选或多选，添加选项字段
								List<QuestionOption> questionOptionList = examCacheService
										.getQuestionOptionList(question.getId());// A,B,C,D
								List<Integer> optionsNo = null;
								if (ExamUtil.hasOptionRand(examInfo)) {// 如果是选项乱序
									optionsNo = shuffleNums(1, questionOptionList.size());// D,B,A,C
									for (int optionNo : optionsNo) {
										_options.add(questionOptionList.get(optionNo - 1).getOptions());
									}
								} else {
									questionOptionList//
											.forEach(questionOption -> _options.add(questionOption.getOptions()));
								}
								_questionMap.put("options", _options);

								List<Object> _answers = new ArrayList<>();
								Map<String, String> optionsNoCache = optionsNoCache(optionsNo);// 选项乱序答案映射
								examCacheService.getQuestionAnswerList(question.getId())//
										.forEach(answer -> {
											if (QuestionUtil.hasSingleChoice(question)) {
												_answers.add(optionsNoCache != null
														? optionsNoCache.get(answer.getAnswer())
														: answer.getAnswer());
											} else {// 多选
												for (String _answer : answer.getAnswer().split(",")) {
													_answers.add(optionsNoCache != null
															? optionsNoCache.get(_answer)
															: _answer);
												}
											}
										});
								_questionMap.put("answers", _answers);
							} else {// 非单选多选试题
								List<Object> _answers = new ArrayList<>();
								examCacheService.getQuestionAnswerList(question.getId())//
										.forEach(answer -> {
											if (QuestionUtil.hasJudge(question)
													|| (QuestionUtil.hasQA(question)
															&& QuestionUtil.hasSubjective(question))) {
												_answers.add(answer.getAnswer());
											} else if (QuestionUtil.hasFillBlank(question)
													|| (QuestionUtil.hasQA(question)
															&& QuestionUtil.hasObjective(question))) {
												_answers.add(answer.getAnswer());
											}
										});
								_questionMap.put("answers", _answers);
							}

							examQuestions.add(_questionMap);
							questionOfUsed.add(question);
							ruleRemainNum--;
						}
					}
				}
			}

			return PageResultEx.ok().data(examQuestions);
		} catch (MyException e) {
			log.error("试卷预览错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("试卷预览错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试用户
	 * 
	 * v1.0 zhanghc 2025年5月19日上午12:14:16
	 * 
	 * @param id
	 * @return PageResult
	 */
	@RequestMapping("/user")
	public PageResult user(Integer id) {
		try {
			Exam exam = examCacheService.getExam(id);
			if (!(CurLoginUserUtil.isSelf(exam.getCreateUserId()) || CurLoginUserUtil.isAdmin())) {
				throw new MyException("无操作权限");
			}

			List<Map<String, Integer>> resultList = examCacheService.getMyExamList(id).stream().map(myExam -> {
				Map<String, Integer> map = new HashMap<>();
				map.put("userId", myExam.getUserId());
				map.put("answerState", myExam.getAnswerState());
				return map;
			}).collect(Collectors.toList());
			return PageResultEx.ok().data(resultList);
		} catch (MyException e) {
			log.error("考试用户错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("考试用户错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试删除
	 * 
	 * v1.0 zhanghc 2017-06-11 09:13:23
	 * 
	 * @param id
	 * @return PageResult
	 */
	@RequestMapping("/del")
	public PageResult del(Integer id) {
		try {
			examService.del(id);
			return PageResult.ok();
		} catch (MyException e) {
			log.error("删除考试错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("删除考试错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试获取
	 * 
	 * v1.0 zhanghc 2021年12月21日下午4:36:14
	 * 
	 * @param id
	 * @return PageResult
	 */
	@RequestMapping("/get")
	public PageResult get(Integer id) {
		try {
			Exam exam = examCacheService.getExam(id);
			return PageResultEx.ok()//
					.addAttr("id", exam.getId())//
					.addAttr("name", exam.getName())//
					.addAttr("paperName", exam.getPaperName())//
					.addAttr("startTime", exam.getStartTime())//
					.addAttr("endTime", exam.getEndTime())//
					.addAttr("markStartTime", exam.getMarkStartTime())//
					.addAttr("markEndTime", exam.getMarkEndTime())//
					.addAttr("markState", exam.getMarkState())//
					.addAttr("scoreState", exam.getScoreState())//
					.addAttr("rankState", exam.getRankState())//
					.addAttr("anonState", exam.getAnonState())//
					.addAttr("passScore", exam.getPassScore())//
					.addAttr("totalScore", exam.getTotalScore())//
					.addAttr("markType", exam.getMarkType())//
					.addAttr("loginType", exam.getLoginType())//
					.addAttr("genType", exam.getGenType())//
					.addAttr("sxes", exam.getSxes())//
					.addAttr("state", exam.getState())//
					.addAttr("userNum", exam.getUserIds().size())//
					.addAttr("userIds", exam.getUserIds())//
					.addAttr("orgIds", exam.getOrgIds())//
					.addAttr("limitMinute", exam.getLimitMinute())//
					.addAttr("retakeNum", exam.getRetakeNum())//
			;//
		} catch (MyException e) {
			log.error("获取考试错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("获取考试错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试获取（用于免登录考试）
	 * 
	 * v1.0 zhanghc 2021年12月21日下午4:36:14
	 * 
	 * @param id
	 * @return PageResult
	 */
	@RequestMapping("/exam-get")
	public PageResult examGet(String name) {
		try {
			Exam exam = examService.getExam(name);
			return PageResultEx.ok()//
					.addAttr("id", exam == null ? null : exam.getId())//
					.addAttr("name", exam == null ? null : exam.getName())//
					.addAttr("loginType", exam == null ? null : exam.getLoginType())//
					.addAttr("loginType", exam == null ? null : exam.getLoginType())//
					.addAttr("startTime", exam == null ? null : exam.getStartTime())//
					.addAttr("endTime", exam == null ? null : exam.getEndTime())//
			;
		} catch (MyException e) {
			log.error("考试获取错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("考试获取错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试变更时间
	 * 
	 * v1.0 zhanghc 2022年4月17日下午6:52:08
	 * 
	 * @param id       考试ID
	 * @param timeType 时间类型：1：考试开始时间；2：考试结束时间；3：阅卷开始时间；4：阅卷结束时间
	 * @param minute   分钟数
	 * @return PageResult
	 */
	@RequestMapping("/time")
	public PageResult time(Integer id, Integer timeType, Integer minute) {
		try {
			examService.time(id, timeType, minute);
			return PageResult.ok();
		} catch (MyException e) {
			log.error("考试变更时间错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("考试变更时间错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试暂停
	 * 
	 * v1.0 zhanghc 2024年1月31日下午1:36:20
	 * 
	 * @param id
	 * @return PageResult
	 */
	@RequestMapping("/pause")
	public PageResult pause(Integer id) {
		try {
			examService.pause(id);
			return PageResultEx.ok();
		} catch (MyException e) {
			log.error("考试暂停错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("考试暂停错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 考试用户添加
	 * 
	 * v1.0 zhanghc 2025年4月9日下午9:21:53
	 * 
	 * @param id
	 * @param orgIds
	 * @param userIds
	 * @return PageResult
	 */
	@RequestMapping("/user-add")
	public PageResult userAdd(Integer id, Integer[] orgIds, Integer[] userIds) {
		try {
			Set<Integer> orgIdSet = CollectionUtil.toSet(orgIds);
			Set<Integer> userIdSet = CollectionUtil.toSet(userIds);
			orgIdSet.stream().forEach(orgId -> {
				userIdSet.addAll(userService.getList(orgId).stream().filter(user -> user.getState() == 1)
						.map(User::getId).collect(Collectors.toSet()));
			});

			examService.userAdd(id, orgIdSet, userIdSet);
			return PageResultEx.ok();
		} catch (MyException e) {
			log.error("考试用户添加错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("考试用户添加错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 成绩查询状态
	 * 
	 * v1.0 zhanghc 2025年2月11日下午1:15:18
	 * 
	 * @param id
	 * @param scoreState
	 * @return PageResult
	 */
	@RequestMapping("/score")
	public PageResult score(Integer id, Integer scoreState) {
		try {
			examService.score(id, scoreState);
			return PageResultEx.ok();
		} catch (MyException e) {
			log.error("成绩查询状态错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("成绩查询状态错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 排名状态
	 * 
	 * v1.0 zhanghc 2025年2月11日下午1:15:18
	 * 
	 * @param id
	 * @param rankState
	 * @return PageResult
	 */
	@RequestMapping("/rank")
	public PageResult rank(Integer id, Integer rankState) {
		try {
			examService.rank(id, rankState);
			return PageResultEx.ok();
		} catch (MyException e) {
			log.error("排名状态错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("排名状态错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 阅卷协助
	 * 
	 * v1.0 zhanghc 2023年9月22日下午4:15:24
	 * 
	 * @param id
	 * @param markUserIds
	 * @return PageResult
	 */
	@RequestMapping("/assist")
	public PageResult assist(Integer id, Integer[] markUserIds) {
		try {
			examService.assist(id, markUserIds);
			return PageResult.ok();
		} catch (MyException e) {
			log.error("阅卷协助错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("阅卷协助错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 阅卷用户列表
	 * 
	 * v1.0 zhanghc 2023年9月26日下午5:12:17
	 * 
	 * @param id
	 * @return PageResult
	 */
	@RequestMapping("/mark-user-list")
	public PageResult markUserList(Integer id) {
		try {
			// 数据校验
			Exam exam = examCacheService.getExam(id);
			if (!(CurLoginUserUtil.isSelf(exam.getCreateUserId()) || CurLoginUserUtil.isAdmin())) {
				throw new MyException("无操作权限");
			}

			// 获取阅卷用户列表
			List<MyMark> myMarkList = myMarkService.getList(id);
			List<Map<String, Object>> resultList = new ArrayList<>();
			for (MyMark myMark : myMarkList) {
				Map<String, Object> result = new HashMap<>();
				User markUser = baseCacheService.getUser(myMark.getMarkUserId());
				result.put("id", markUser.getId());
				result.put("name", markUser.getName());
				resultList.add(result);
			}
			return PageResultEx.ok().data(resultList);
		} catch (MyException e) {
			log.error("阅卷用户列表错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("阅卷用户列表错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 乱序数字（参考ExamServiceImpl.shuffleNums）
	 * 
	 * @param start 开始
	 * @param end   结束
	 * @return List<Integer>
	 */
	private List<Integer> shuffleNums(int start, int end) {
		Integer[] shuffleNums = new Integer[end - start + 1];
		for (int i = 0; i < shuffleNums.length; i++) {
			shuffleNums[i] = start + i;
		}

		Collections.shuffle(CollectionUtil.toList(shuffleNums));
		return Arrays.asList(shuffleNums);
	}

	/**
	 * 选项乱序答案映射（参考MyExamQuestion.getOptionsNoCache）<br/>
	 * 4,1,3,2 => {D:A, A:B, C:C, B:D}
	 * 
	 * @param optionsNo 选项乱序
	 * @return Map<String, String>
	 */
	private Map<String, String> optionsNoCache(List<Integer> optionsNo) {
		if (optionsNo == null) {
			return null;
		}

		Map<String, String> cache = new HashMap<>();
		for (int i = 0; i < optionsNo.size(); i++) {
			cache.put(String.format("%s", (char) (64 + optionsNo.get(i))), String.format("%s", (char) (65 + i)));
		}
		return cache;
	}
}