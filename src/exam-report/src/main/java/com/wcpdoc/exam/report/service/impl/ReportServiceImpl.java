package com.wcpdoc.exam.report.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.apache.commons.math3.stat.StatUtils;
import org.apache.commons.math3.stat.descriptive.moment.StandardDeviation;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.query.MPJQueryWrapper;
import com.wcpdoc.base.constant.BaseConstant;
import com.wcpdoc.base.entity.Dict;
import com.wcpdoc.base.entity.User;
import com.wcpdoc.base.service.BaseCacheService;
import com.wcpdoc.base.service.DictService;
import com.wcpdoc.base.service.UserService;
import com.wcpdoc.core.dao.RBaseDao;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.core.exception.MyException;
import com.wcpdoc.core.service.impl.BaseServiceImp;
import com.wcpdoc.core.util.BigDecimalUtil;
import com.wcpdoc.core.util.ValidateUtil;
import com.wcpdoc.exam.core.entity.Exam;
import com.wcpdoc.exam.core.entity.ExamQuestion;
import com.wcpdoc.exam.core.entity.ExamRule;
import com.wcpdoc.exam.core.entity.Exer;
import com.wcpdoc.exam.core.entity.MyExam;
import com.wcpdoc.exam.core.entity.MyExamQuestion;
import com.wcpdoc.exam.core.entity.MyMark;
import com.wcpdoc.exam.core.entity.Question;
import com.wcpdoc.exam.core.dao.MyExamQuestionDao;
import com.wcpdoc.exam.core.service.ExamCacheService;
import com.wcpdoc.exam.core.service.ExamQuestionService;
import com.wcpdoc.exam.core.service.ExamRuleService;
import com.wcpdoc.exam.core.service.ExamService;
import com.wcpdoc.exam.core.service.ExerService;
import com.wcpdoc.exam.core.service.MyExamService;
import com.wcpdoc.exam.core.service.MyMarkService;
import com.wcpdoc.exam.core.service.QuestionService;
import com.wcpdoc.exam.report.service.ReportService;

import lombok.RequiredArgsConstructor;

/**
 * 报表服务层实现
 * 
 * v1.0 zhanghc 2017年8月29日下午2:03:36
 */
@Service
@RequiredArgsConstructor
public class ReportServiceImpl extends BaseServiceImp<Object> implements ReportService {
	private final MyMarkService myMarkService;
	private final DictService dictService;
	private final BaseCacheService baseCacheService;
	private final ExamQuestionService examQuestionService;
	private final ExamRuleService examRuleService;
	private final ExerService exerService;
	private final ExamCacheService examCacheService;
	private final ExamService examService;
	private final MyExamService myExamService;
	private final QuestionService questionService;
	private final UserService userService;
	private final MyExamQuestionDao myExamQuestionDao;

	@Override
	public RBaseDao<Object> getDao() {
		return null;
	}

	@Override
	public Map<String, Object> userHome() {
		// 首页展示我的考试场数，只统计已发布的考试
		Integer curUserId = getCurUser().getId();
		Map<Integer, Exam> examCache = examService.list(new LambdaQueryWrapper<Exam>()//
				.eq(Exam::getState, 1))//
				.stream()//
				.collect(Collectors.toMap(Exam::getId, Function.identity()));
		List<MyExam> myExamList = myExamService.list(new LambdaQueryWrapper<MyExam>()//
				.eq(MyExam::getUserId, curUserId))//
				.stream()//
				.filter(myExam -> examCache.get(myExam.getExamId()) != null)//
				.collect(Collectors.toList());

		// 首页展示我的及格次数，只统计考试结束，并且成绩公开的考试
		List<MyExam> myExamOfPassList = myExamList.stream()//
				.filter(myExam -> examCache.get(myExam.getExamId()).getMarkState() == 3
						&& examCache.get(myExam.getExamId()).getScoreState() != 2 && myExam.getAnswerState() == 1)//
				.collect(Collectors.toList());

		// 首页展示我的最高排名，只统计考试结束，并且排名公开的考试
		MyExam myExamOfTopRank = myExamList.stream()//
				.filter(myExam -> examCache.get(myExam.getExamId()).getMarkState() == 3
						&& examCache.get(myExam.getExamId()).getRankState() == 1)//
				.min(Comparator.comparingInt(MyExam::getNo)).orElse(null);

		// 首页展示我的练习数量
		List<Exer> exerList = exerService.list(new LambdaQueryWrapper<Exer>()//
				.eq(Exer::getState, 1)//
				.and(c -> c.like(Exer::getUserIds, String.format("%%,%s,%%", curUserId)).or()
						.isNull(Exer::getUserIds)));

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("examNum", myExamList.size());
		result.put("exerNum", exerList.size());
		result.put("passExamNum", myExamOfPassList.size());
		result.put("topRank", myExamOfTopRank == null ? 0 : myExamOfTopRank.getNo());
		return result;
	}

	@Override
	public Map<String, Object> adminHome() {
		// 首页展示考试场数，只统计已发布的考试，包括管理员和子管理员创建的考试
		long examNum = examService.count(new LambdaQueryWrapper<Exam>()//
				.in(Exam::getState, 1, 2));
		// 首页展示试题数量，包括管理员和子管理员创建的试题
		long questionNum = questionService.count(new LambdaQueryWrapper<Question>()//
				.eq(Question::getState, 1));
		// 首页展示练习数量，包括管理员和子管理员创建的练习
		long exerNum = exerService.count(new LambdaQueryWrapper<Exer>()//
				.eq(Exer::getState, 1));
		// 首页展示考试用户数量，包括管理员和子管理员创建的考试用户
		long userNum = userService.count(new LambdaQueryWrapper<User>()//
				.in(User::getState, 1, 2)//
				.eq(User::getRole, BaseConstant.EXAM_USER));

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("examNum", examNum);
		result.put("questionNum", questionNum);
		result.put("exerNum", exerNum);
		result.put("userNum", userNum);
		return result;
	}

	@Override
	public Map<String, Object> subAdminHome() {
		// 首页展示考试场数，只统计已发布的考试
		Integer subAdminUserId = getCurUser().getId();
		long examNum = examService.count(new LambdaQueryWrapper<Exam>()//
				.in(Exam::getState, 1, 2)//
				.eq(Exam::getCreateUserId, subAdminUserId));
		// 首页展示试题数量
		long questionNum = questionService.count(new LambdaQueryWrapper<Question>()//
				.eq(Question::getState, 1)//
				.eq(Question::getCreateUserId, subAdminUserId));
		// 首页展示练习数量
//		long exerNum = exerService.count(new LambdaQueryWrapper<Exer>()//
//				.eq(Exer::getState, 1)//
//				.eq(Exer::getCreateUserId, subAdminUserId));
		// 首页展示考试用户数量
		int examUserNum = baseCacheService.getUser(subAdminUserId).getUserIds().size();

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("examNum", examNum);
		result.put("questionNum", questionNum);
//		result.put("exerNum", exerNum);
		result.put("userNum", examUserNum);
		return result;
	}

	@Override
	public Map<String, Object> markUserHome() {
		// 首页展示总考试场数
		Map<Integer, Exam> examCache = examService.list(new LambdaQueryWrapper<Exam>()//
				.eq(Exam::getState, 1))//
				.stream()//
				.collect(Collectors.toMap(Exam::getId, Function.identity()));
		Integer markUserId = getCurUser().getId();
		List<MyMark> myMakrList = myMarkService.list(new LambdaQueryWrapper<MyMark>()//
				.eq(MyMark::getMarkUserId, markUserId))//
				.stream()//
				.filter(myMark -> examCache.get(myMark.getExamId()) != null)//
				.collect(Collectors.toList());

		// 首页展示未阅卷场数
		List<MyMark> myMarkOfUnMarkList = myMakrList.stream()//
				.filter(myMark -> examCache.get(myMark.getExamId()).getMarkState() != 3)//
				.collect(Collectors.toList());
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("unMarkNum", myMarkOfUnMarkList.size());
		result.put("examNum", myMakrList.size());
		return result;
	}

	@Override
	public Map<String, Object> questionStatis(Integer questionBankId) {
		// 数据校验
		if (!ValidateUtil.isValid(questionBankId)) {
			throw new MyException("参数错误：questionBankId");
		}

		// 统计数据
		List<Question> questionList = questionService.getList(questionBankId);
		Map<Integer, Integer> typeStatis = new HashMap<>();
		Map<Integer, Integer> markTypeStatis = new HashMap<>();
		for (Question question : questionList) {
			if (typeStatis.get(question.getType()) == null) {
				typeStatis.put(question.getType(), 0);
			}
			typeStatis.put(question.getType(), typeStatis.get(question.getType()) + 1);
			if (markTypeStatis.get(question.getMarkType()) == null) {
				markTypeStatis.put(question.getMarkType(), 0);
			}
			markTypeStatis.put(question.getMarkType(), markTypeStatis.get(question.getMarkType()) + 1);
		}

		// 组合成接口需要的格式
		Map<String, Object> result = new HashMap<>();
		List<Dict> typeDictList = dictService.getList("QUESTION_TYPE");
		List<Map<String, Object>> typeList = new ArrayList<Map<String, Object>>();// 类型列表
		for (Dict typeDict : typeDictList) {
			Map<String, Object> typeResult = new HashMap<>();
			typeResult.put("name", typeDict.getDictKey());
			typeResult.put("value", typeStatis.get(Integer.parseInt(typeDict.getDictKey())) == null ? 0
					: typeStatis.get(Integer.parseInt(typeDict.getDictKey())));
			typeList.add(typeResult);
		}
		result.put("typeList", typeList);

		List<Map<String, Object>> markTypeList = new ArrayList<Map<String, Object>>(); // 智能列表
		for (int i = 1; i <= 2; i++) {
			Map<String, Object> markResult = new HashMap<>();
			markResult.put("name", i);
			markResult.put("value", markTypeStatis.get(i) == null ? 0 : markTypeStatis.get(i));
			markTypeList.add(markResult);
		}
		result.put("markTypeList", markTypeList);

		return result;
	}

	@Override
	public Map<String, Object> examStatis(Integer examId) {
		// 数据校验
		if (!ValidateUtil.isValid(examId)) {
			throw new MyException("参数错误：examId");
		}
		Exam exam = examCacheService.getExam(examId);
		if (ValidateUtil.isValid(exam.getEndTime()) && exam.getEndTime().getTime() >= System.currentTimeMillis()) {
			throw new MyException("考试未结束");
		}
		if (ValidateUtil.isValid(exam.getMarkEndTime())
				&& exam.getMarkEndTime().getTime() >= System.currentTimeMillis()) {
			throw new MyException("阅卷未结束");
		}
		if (exam.getMarkState() != 3) {
			throw new MyException("阅卷未结束");
		}

		// 获取试卷、人员成绩信息
		List<MyExam> myExamList = examCacheService.getMyExamList(examId);// 我的考试信息
		List<Question> questionList = new ArrayList<>();// 试题列表
		List<ExamQuestion> examQuestionList = examQuestionService.getList(examId);// 试卷信息
		List<ExamRule> examRuleList = null;// 考试规则列表
		if (exam.getGenType() == 1) {// 如果是人工组卷，查询试题
			for (ExamQuestion examQuestion : examQuestionList) {
				if (examQuestion.getType() == 2) {
					questionList.add(examCacheService.getQuestion(examQuestion.getQuestionId()));
				}
			}
		} else {// 如果是随机组卷，查询考试规则
			examRuleList = examRuleService.getList(examId);
		}

		// 统计考试信息
		Map<String, Object> result = new HashMap<String, Object>();
		{
			int userNum = myExamList.size();// 考试人数
			int missUserNum = 0; // 未考试人数
			int failUserNum = 0;// 不及格人数
			for (MyExam myExam : myExamList) {
				missUserNum += myExam.getState() == 1 ? 1 : 0;
				failUserNum += myExam.getAnswerState() == 2 ? 1 : 0;
			}
			result.put("userNum", userNum);
			result.put("missUserNum", missUserNum);
			result.put("failUserNum", failUserNum);
		}

		{
			int questionNum = 0;// 试题数量
			int objectiveQuestionNum = 0;// 客观题数量
			if (exam.getGenType() == 1) {
				questionNum = questionList.size();
				for (Question question : questionList) {
					objectiveQuestionNum += question.getMarkType() == 1 ? 1 : 0;
				}
			} else {
				for (ExamRule examRule : examRuleList) {
					if (examRule.getType() == 2) {
						questionNum += examRule.getNum();
						objectiveQuestionNum += examRule.getMarkType() == 1 ? examRule.getNum() : 0;
					}
				}
			}
			result.put("questionNum", questionNum);
			result.put("objectiveQuestionNum", objectiveQuestionNum);
		}

		{
			List<Double> scoreList = new ArrayList<>();
			for (MyExam myExam : myExamList) {
				if (myExam.getState() == 1) {// 排除掉未考试的
					continue;
				}

				scoreList.add(myExam.getTotalScore().doubleValue());
			}

			if (!ValidateUtil.isValid(scoreList)) {
				result.put("avgScore", 0);
				result.put("minScore", 0);
				result.put("maxScore", 0);
				result.put("sdScore", 0);
			} else {
				double[] scores = new double[scoreList.size()];
				for (int i = 0; i < scoreList.size(); i++) {
					scores[i] = scoreList.get(i).doubleValue();
				}

				StandardDeviation standardDeviation = new StandardDeviation(false);
				result.put("avgScore", BigDecimalUtil.newInstance(StatUtils.mean(scores)).div(1, 1).getResult());
				result.put("minScore", StatUtils.min(scores));
				result.put("maxScore", StatUtils.max(scores));
				result.put("sdScore",
						BigDecimalUtil.newInstance(standardDeviation.evaluate(scores)).div(1, 0).getResult());
			}
		}

		// 统计试题类型占比
		List<Dict> dictList = dictService.getList("QUESTION_TYPE");
		List<Map<String, Object>> typeResultList = new ArrayList<Map<String, Object>>();
		Map<String, Map<String, Object>> typeCache = new HashMap<>();
		for (Dict dict : dictList) {
			Map<String, Object> map = new HashMap<>();
			map.put("key", dict.getDictKey());// 试题类型关键词
			map.put("name", dict.getDictValue());// 试题类型名称
			map.put("value", 0);// 试题类型总数

			typeCache.put(dict.getDictKey(), map);
			typeResultList.add(map);
		}

		if (exam.getGenType() == 1) {
			for (Question question : questionList) {
				Map<String, Object> map = typeCache.get(question.getType().toString());
				map.put("value", (int) map.get("value") + 1);// 按分类累加
			}
		} else {
			for (ExamRule examRule : examRuleList) {
				if (examRule.getType() == 2) {
					Map<String, Object> map = typeCache.get(examRule.getQuestionType().toString());
					map.put("value", (int) map.get("value") + examRule.getNum());// 按分类累加
				}
			}
		}

		for (Map<String, Object> typeResult : typeResultList) {
			typeResult.remove("key");// 接口没有这个字段，移除掉
		}
		result.put("questionTypeList", typeResultList);

		// 统计分数段占比
		int scoreGrade = BigDecimalUtil.newInstance(exam.getTotalScore()).div(5, 0).getResult().intValue();// 分数分成5等分进行人数统计（如：20,40,60,80,100）
		List<Map<String, Object>> scoreGradeResultList = new ArrayList<Map<String, Object>>();
		for (int i = 0; i < 5; i++) {
			Map<String, Object> map = new HashMap<>();
			int minScore = scoreGrade * (i);
			int maxScore = scoreGrade * (i + 1);
			int userNum = 0;
			for (MyExam myExam : myExamList) {
				if (myExam.getState() == 1) {// 排除掉未考试的
					continue;
				}

				if (i < 4) {
					if (myExam.getTotalScore().doubleValue() >= minScore
							&& myExam.getTotalScore().doubleValue() < maxScore) {// 不包括最大边界值，如60不属于50分数段，[50-60)
						userNum++;
					}
				} else if (myExam.getTotalScore().doubleValue() >= minScore // 最后的100分包含进去,[80-100]
						&& myExam.getTotalScore().doubleValue() <= maxScore) {
					userNum++;
				}
			}

			map.put("name", "<" + maxScore);// 名称
			if (i == 4) {
				map.put("name", "<=" + maxScore);
			}
			map.put("value", userNum);// 人数
			scoreGradeResultList.add(map);
		}

		result.put("scoreGradeList", scoreGradeResultList);
		return result;
	}

	@Override
	public PageOut examRankListpage(PageIn pageIn) {
		Page<Map<String, Object>> page = myExamService.selectJoinMapsPage(pageIn.toPage(), //
				new MPJQueryWrapper<MyExam>().setAlias("MY_EXAM")// 我的考试
						.innerJoin("EXM_EXAM EXAM ON MY_EXAM.EXAM_ID = EXAM.ID")// 考试用
						.innerJoin("SYS_USER USER ON MY_EXAM.USER_ID = USER.ID")// 考试用户
						.leftJoin("SYS_USER MARK_USER ON MY_EXAM.MARK_USER_ID = MARK_USER.ID")// 阅卷用户
						.leftJoin("SYS_ORG ORG ON USER.ORG_ID = ORG.ID")// 机构名称
						.select("MY_EXAM.EXAM_ID, MY_EXAM.NO AS MY_EXAM_NO", // 排名
								"USER.ID AS USER_ID", "USER.LOGIN_NAME AS LOGIN_NAME", "USER.NAME AS USER_NAME",
								"ORG.NAME AS ORG_NAME", // 用户机构信息
								"MY_EXAM.STATE AS MY_EXAM_STATE", "MY_EXAM.MARK_STATE AS MY_EXAM_MARK_STATE",
								"MY_EXAM.ANSWER_STATE AS MY_EXAM_ANSWER_STATE", // 考试状态信息
								"MY_EXAM.ANSWER_START_TIME AS MY_EXAM_ANSWER_START_TIME",
								"MY_EXAM.ANSWER_END_TIME AS MY_EXAM_ANSWER_END_TIME", // 答题时间
								"MY_EXAM.MARK_START_TIME AS MY_EXAM_MARK_START_TIME",
								"MY_EXAM.MARK_END_TIME AS MY_EXAM_MARK_END_TIME", // 阅卷时间
								"MY_EXAM.TOTAL_SCORE AS MY_EXAM_TOTAL_SCORE", // 用户分数
								"EXAM.MARK_TYPE AS EXAM_MARK_TYPE", "EXAM.MARK_STATE AS EXAM_MARK_STATE")// 考试信息，用于判断如果是主观题试卷，分数应该考试结束才显示
						.like(pageIn.hasParm("userName"), "USER.NAME", pageIn.getParm("userName"))//
						.like(pageIn.hasParm("orgName"), "ORG.NAME", pageIn.getParm("orgName"))//
						.eq("MY_EXAM.EXAM_ID", pageIn.getParm("examId"))//
						.orderByAsc("MY_EXAM.NO")//
						.orderByDesc("MY_EXAM.ANSWER_END_TIME"));
		return new PageOut(page.getRecords(), page.getTotal());
	}

	@Override
	public Map<String, Object> examAnswerStatis(Integer examId) {
		// 数据校验
		if (!ValidateUtil.isValid(examId)) {
			throw new MyException("参数错误：examId");
		}

		Exam exam = examCacheService.getExam(examId);
		if (exam.getMarkState() != 3) {
			throw new MyException("阅卷未结束");
		}

		// 计算时间粒度
		long durationMs = exam.getEndTime().getTime() - exam.getStartTime().getTime();
		int intervalMinutes = calculateIntervalMinutes(durationMs);

		// 获取原始统计数据
		List<Map<String, Object>> rawStats = myExamQuestionDao.getAnswerStats(examId, intervalMinutes);
		List<MyExam> myExamList = examCacheService.getMyExamList(examId);

		// 格式化并补全缺失时间点
		return formatAnswerActivityResult(rawStats, myExamList, exam.getStartTime(), exam.getEndTime(), intervalMinutes);
	}

	/**
	 * 根据考试时长计算时间粒度（分钟）
	 */
	private int calculateIntervalMinutes(long durationMs) {
		long durationMinutes = durationMs / 60000;

		if (durationMinutes <= 120) {
			return 1;       // 1分钟粒度
		} else if (durationMinutes <= 1440) {  // 24小时
			return 5;       // 5分钟粒度
		} else if (durationMinutes <= 10080) { // 7天
			return 60;      // 1小时粒度
		} else {
			return 1440;    // 1天粒度
		}
	}

	/**
	 * 格式化答题活跃度统计结果（补全缺失时间点）
	 */
	private Map<String, Object> formatAnswerActivityResult(
			List<Map<String, Object>> rawStats,
			List<MyExam> myExamList,
			java.util.Date startTime,
			java.util.Date endTime,
			int intervalMinutes) {

		Map<String, Object> result = new HashMap<>();
		List<String> timeLabels = new ArrayList<>();
		List<Integer> answerCounts = new ArrayList<>();
		List<Integer> entryCounts = new ArrayList<>();
		List<Integer> submitCounts = new ArrayList<>();

		// 创建时间偏移 -> 答题数量的映射
		Map<Integer, Integer> answerMap = new HashMap<>();
		for (Map<String, Object> stat : rawStats) {
			int timeOffset = ((Number) stat.get("timeOffset")).intValue();
			int count = ((Number) stat.get("answerCount")).intValue();
			answerMap.put(timeOffset, count);
		}

		// 从缓存的myExamList统计进入人数和交卷人数
		long startMs = startTime.getTime();
		Map<Integer, Integer> entryMap = new HashMap<>();
		Map<Integer, Integer> submitMap = new HashMap<>();
		for (MyExam myExam : myExamList) {
			if (myExam.getAnswerStartTime() != null) {
				int offset = (int) ((myExam.getAnswerStartTime().getTime() - startMs) / 60000 / intervalMinutes * intervalMinutes);
				if (offset >= 0) {
					entryMap.merge(offset, 1, Integer::sum);
				}
			}
			if (myExam.getAnswerEndTime() != null) {
				int offset = (int) ((myExam.getAnswerEndTime().getTime() - startMs) / 60000 / intervalMinutes * intervalMinutes);
				if (offset >= 0) {
					submitMap.merge(offset, 1, Integer::sum);
				}
			}
		}

		// 计算总时长（分钟）
		long durationMinutes = (endTime.getTime() - startTime.getTime()) / 60000;

		// 补全所有时间点
		java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MM-dd HH:mm");
		for (int offset = 0; offset <= durationMinutes; offset += intervalMinutes) {
			// 生成时间标签
			java.util.Date timePoint = new java.util.Date(startTime.getTime() + offset * 60000);
			String label = sdf.format(timePoint);
			timeLabels.add(label);

			// 获取对应数量（缺失则补0）
			answerCounts.add(answerMap.getOrDefault(offset, 0));
			entryCounts.add(entryMap.getOrDefault(offset, 0));
			submitCounts.add(submitMap.getOrDefault(offset, 0));
		}

		result.put("timeLabels", timeLabels);
		result.put("answerCounts", answerCounts);
		result.put("entryCounts", entryCounts);
		result.put("submitCounts", submitCounts);

		return result;
	}

	@Override
	public PageOut examWrongQuestionListpage(PageIn pageIn) {
		Page<Map<String, Object>> page = myExamQuestionDao.selectJoinMapsPage(pageIn.toPage(), //
				new MPJQueryWrapper<MyExamQuestion>().setAlias("MY_EXAM_QUESTION")//
						.innerJoin("EXM_QUESTION QUESTION ON MY_EXAM_QUESTION.QUESTION_ID = QUESTION.ID")//
						.select("QUESTION.TITLE AS QUESTION_TITLE", "COUNT(*) AS WRONG_NUM")//
						.eq("MY_EXAM_QUESTION.EXAM_ID", pageIn.getParm("examId"))//
						.apply("MY_EXAM_QUESTION.USER_SCORE <> MY_EXAM_QUESTION.SCORE")//
						.like(pageIn.hasParm("questionTitle"), "QUESTION.TITLE", pageIn.getParm("questionTitle"))//
						.groupBy("QUESTION.ID", "QUESTION.TITLE")//
						.orderByDesc("WRONG_NUM"));
		return new PageOut(page.getRecords(), page.getTotal());
	}

}