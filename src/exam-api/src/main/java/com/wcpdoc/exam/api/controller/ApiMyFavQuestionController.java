package com.wcpdoc.exam.api.controller;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wcpdoc.core.controller.BaseController;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.core.entity.PageResult;
import com.wcpdoc.core.entity.PageResultEx;
import com.wcpdoc.core.exception.MyException;
import com.wcpdoc.base.entity.User;
import com.wcpdoc.base.service.BaseCacheService;
import com.wcpdoc.core.util.StringUtil;
import com.wcpdoc.core.util.ValidateUtil;
import com.wcpdoc.exam.core.entity.Exer;
import com.wcpdoc.exam.core.entity.MyExer;
import com.wcpdoc.exam.core.entity.MyExerQuestion;
import com.wcpdoc.exam.core.entity.MyFavQuestion;
import com.wcpdoc.exam.core.entity.Question;
import com.wcpdoc.exam.core.entity.QuestionAnswer;
import com.wcpdoc.exam.core.entity.QuestionOption;
import com.wcpdoc.exam.core.entity.ex.QuestionPart;
import com.wcpdoc.exam.core.service.ExamCacheService;
import com.wcpdoc.exam.core.service.ExerService;
import com.wcpdoc.exam.core.service.MyExerQuestionService;
import com.wcpdoc.exam.core.service.MyExerService;
import com.wcpdoc.exam.core.service.MyFavQuestionService;
import com.wcpdoc.exam.core.util.QuestionUtil;
import com.wcpdoc.search.service.DocIndexService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 我的收藏控制层
 * 
 * v1.0 zhanghc 2026-08-04 14:46:08
 */
@RestController
@RequestMapping("/api/my-fav-question")
@RequiredArgsConstructor
@Slf4j
public class ApiMyFavQuestionController extends BaseController {
	private final MyFavQuestionService myFavQuestionService;
	private final ExamCacheService examCacheService;
	private final DocIndexService docIndexService;
	private final BaseCacheService baseCacheService;
	private final MyExerService myExerService;
	private final ExerService exerService;
	private final MyExerQuestionService myExerQuestionService;

	/**
	 * 我的收藏列表
	 * 
	 * v1.0 zhanghc 2026-08-04 14:46:08
	 * 
	 * @param pageIn
	 * @return pageOut
	 */
	@RequestMapping("/listpage")
	public PageResult listpage(PageIn pageIn) {
		try {
			pageIn.addParm("curUserId", getCurUser().getId());
			PageOut pageOut = myFavQuestionService.getListpage(pageIn);
			return PageResultEx.ok().data(pageOut);
		} catch (Exception e) {
			log.error("我的收藏列表错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 我的收藏试题
	 * 
	 * v1.0 zhanghc 2026-08-04 14:46:08
	 * 
	 * @param questionId
	 * @return PageResult
	 */
	@RequestMapping("/question")
	public PageResult question(Integer questionId) {
		try {
			// 数据校验
			if (!ValidateUtil.isValid(questionId)) {
				throw new MyException("参数错误：questionId");
			}
			MyFavQuestion myFavQuestion = myFavQuestionService.getMyFavQuestion(getCurUser().getId(), questionId);
			if (myFavQuestion == null) {
				throw new MyException("参数错误：questionId");
			}

			// 组装试题
			Question question = examCacheService.getQuestion(myFavQuestion.getQuestionId());
			QuestionPart questionPart = new QuestionPart();
			questionPart.setType(2);
			questionPart.setQuestionId(question.getId());
			questionPart.setQuestionType(question.getType());
			questionPart.setMarkType(question.getMarkType());
			questionPart.setTitle(question.getTitle());
			questionPart.setImgFileIds(question.getImgFileIds());
			questionPart.setVideoFileId(question.getVideoFileId());
			questionPart.setMarkOptions(question.getMarkOptions());
			questionPart.setScore(question.getScore());
			questionPart.setUserScore(null);
			if (QuestionUtil.hasSingleChoice(question) || QuestionUtil.hasMultipleChoice(question)) {// 组装试题选项
				List<QuestionOption> questionOptionList = examCacheService.getQuestionOptionList(question.getId());
				for (QuestionOption questionOption : questionOptionList) {
					questionPart.getOptions().add(questionOption.getOptions());
				}
			}

			{// 组装标准答案
				questionPart.setAnalysis(question.getAnalysis());
				List<QuestionAnswer> questionAnswerList = examCacheService.getQuestionAnswerList(question.getId());
				for (QuestionAnswer answer : questionAnswerList) {
					if (QuestionUtil.hasJudge(question)
							|| (QuestionUtil.hasQA(question) && QuestionUtil.hasSubjective(question))) {
						questionPart.getAnswers().add(answer.getAnswer());
					} else if (QuestionUtil.hasSingleChoice(question)) {
						questionPart.getAnswers().add(answer.getAnswer());
					} else if (QuestionUtil.hasMultipleChoice(question)) {
						String[] answers = answer.getAnswer().split(",");
						Collections.addAll(questionPart.getAnswers(), answers);
					} else if (QuestionUtil.hasFillBlank(question)
							|| (QuestionUtil.hasQA(question) && QuestionUtil.hasObjective(question))) {
						questionPart.getAnswers().add(answer.getAnswer());
					}
				}
			}

			{ // 如果题库有相关资料则进行检索
				StringBuilder content = new StringBuilder();
				content.append(questionPart.getTitle());

				if (QuestionUtil.hasSingleChoice(question) || QuestionUtil.hasMultipleChoice(question)) {// 单选多选，不用答案ABCD，用对应的选项内容
					for (Object answer : questionPart.getAnswers()) {
						String option = questionPart.getOptions().get(((String) answer).charAt(0) - 'A');
						content.append(option);
					}
				} else if (QuestionUtil.hasQA(question) || QuestionUtil.hasFillBlank(question)) {// 填空问答用答案；判断不用（因为只有对错）
					content.append(StringUtil.join(questionPart.getAnswers(), ""));
				}
				if (ValidateUtil.isValid(question.getAnalysis())) {// 如果有解析也检索，效果更好
					content.append(question.getAnalysis());
				}

				questionPart
						.setDocSummaryList(docIndexService.search(question.getQuestionBankId(), content.toString(), 3));
			}

			return PageResultEx.ok().data(questionPart);
		} catch (MyException e) {
			log.error("我的收藏试题错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("我的收藏试题错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 我的收藏收藏试题
	 * 
	 * v1.0 zhanghc 2025-06-25 21:53:21
	 * 
	 * @param exerId     练习ID（我的收藏调用接口时，没有exerId）
	 * @param questionId 试题ID
	 * @return PageResult
	 */
	@RequestMapping("/fav")
	public PageResult fav(Integer exerId, Integer questionId) {
		try {
			// 数据校验
			if (!ValidateUtil.isValid(questionId)) {
				throw new MyException("参数错误：questionId");
			}
			MyFavQuestion myFavQuestion = myFavQuestionService.getMyFavQuestion(getCurUser().getId(), questionId);
			if (!ValidateUtil.isValid(exerId)) {// 如果是从个人中心的我的收藏点击过来的
				if (myFavQuestion == null) // 已收藏则删除；未收藏则不能再收藏（不知道关联的哪个练习）
					throw new MyException("未收藏该试题");
			}
			
			if (ValidateUtil.isValid(exerId)) {
				MyExerQuestion myExerQuestion = myExerQuestionService.getMyExerQuestion(exerId, questionId);
				if (myExerQuestion == null) {
					throw new MyException("无操作权限");
				}
				MyExer myExer = myExerService.getById(exerId);
				if (myExer == null) {
					throw new MyException("参数错误：exerId");
				}
				if (myExer.getUserId().intValue() != getCurUser().getId().intValue()) {
					throw new MyException("无操作权限");
				}
				Exer exer = exerService.getById(myExer.getExerId());
				if (exer == null) {
					throw new MyException("参数错误：exerId");
				}
				if (exer.getState() == 0) {
					throw new MyException("已删除");
				}
				if (exer.getState() == 2) {
					throw new MyException("已暂停");
				}
				User curUser = baseCacheService.getUser(getCurUser().getId());
				if (!(exer.getOrgIds().contains(curUser.getOrgId()) || exer.getUserIds().contains(curUser.getId()))) {
					throw new MyException("无操作权限");
				}
			}

			// 收藏
			if (myFavQuestion != null) {
				myFavQuestionService.removeById(myFavQuestion.getId());
				return PageResult.ok();
			}

			MyExerQuestion myExerQuestion = myExerQuestionService.getMyExerQuestion(exerId, questionId);
			MyExer myExer = myExerService.getById(exerId);
			Exer exer = exerService.getById(myExer.getExerId());
			myFavQuestion = new MyFavQuestion();
			myFavQuestion.setUserId(getCurUser().getId());
			myFavQuestion.setQuestionId(questionId);
			myFavQuestion.setQuestionType(myExerQuestion.getQuestionType());
			myFavQuestion.setFavTime(new Date());
			myFavQuestion.setFavSource(exer.getName());
			myFavQuestion.setUpdateUserId(getCurUser().getId());
			myFavQuestion.setUpdateTime(new Date());
			myFavQuestionService.save(myFavQuestion);
			return PageResult.ok();
		} catch (MyException e) {
			log.error("我的收藏收藏试题错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("我的收藏收藏试题错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 我的收藏试题列表
	 * 
	 * v1.0 zhanghc 2025年9月29日下午9:48:29
	 * 
	 * @return PageResult
	 */
	@RequestMapping("/question-list")
	public PageResult questionList() {
		try {
			List<MyFavQuestion> myFavQuestionList = myFavQuestionService.getList(getCurUser().getId());
			return PageResultEx.ok()
					.data(myFavQuestionList.stream().map(MyFavQuestion::getQuestionId).collect(Collectors.toList()));
		} catch (MyException e) {
			log.error("我的收藏试题列表错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("我的收藏试题列表错误：", e);
			return PageResult.err();
		}
	}
}
