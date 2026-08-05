package com.wcpdoc.exam.api.controller;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wcpdoc.core.controller.BaseController;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.core.entity.PageResult;
import com.wcpdoc.core.entity.PageResultEx;
import com.wcpdoc.core.exception.MyException;
import com.wcpdoc.core.util.StringUtil;
import com.wcpdoc.core.util.ValidateUtil;
import com.wcpdoc.exam.core.entity.MyWrongQuestion;
import com.wcpdoc.exam.core.entity.Question;
import com.wcpdoc.exam.core.entity.QuestionAnswer;
import com.wcpdoc.exam.core.entity.QuestionOption;
import com.wcpdoc.exam.core.entity.ex.QuestionPart;
import com.wcpdoc.exam.core.service.ExamCacheService;
import com.wcpdoc.exam.core.service.MyWrongQuestionService;
import com.wcpdoc.exam.core.util.QuestionUtil;
import com.wcpdoc.search.service.DocIndexService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 我的错题控制层
 * 
 * v1.0 zhanghc 2026-08-04 14:46:08
 */
@RestController
@RequestMapping("/api/my-wrong-question")
@RequiredArgsConstructor
@Slf4j
public class ApiMyWrongQuestionController extends BaseController {
	private final MyWrongQuestionService myWrongQuestionService;
	private final ExamCacheService examCacheService;
	private final DocIndexService docIndexService;

	/**
	 * 我的错题列表
	 * 
	 * v1.0 zhanghc zhanghc 2026-08-04 14:46:08
	 * 
	 * @param pageIn
	 * @return pageOut
	 */
	@RequestMapping("/listpage")
	public PageResult listpage(PageIn pageIn) {
		try {
			pageIn.addParm("curUserId", getCurUser().getId());
			PageOut pageOut = myWrongQuestionService.getListpage(pageIn);
			return PageResultEx.ok().data(pageOut);
		} catch (Exception e) {
			log.error("我的错题列表错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 我的错题试题
	 * 
	 * v1.0 zhanghc 2026-08-04 14:46:08
	 * 
	 * @param exerId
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
			MyWrongQuestion myWrongQuestion = myWrongQuestionService.getMyWrongQuestion(getCurUser().getId(),
					questionId);
			if (myWrongQuestion == null) {
				throw new MyException("参数错误：questionId");
			}

			// 组装试题
			Question question = examCacheService.getQuestion(myWrongQuestion.getQuestionId());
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
			log.error("我的错题试题错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("我的错题试题错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 我的错题已掌握
	 * 
	 * v1.0 zhanghc 2025-06-25 23:26:03
	 * 
	 * @param questionId 试题ID
	 * @return PageResult
	 */
	@RequestMapping("/mastered")
	public PageResult mastered(Integer questionId) {
		try {
			// 数据校验
			if (!ValidateUtil.isValid(questionId)) {
				throw new MyException("参数错误：questionId");
			}
			MyWrongQuestion myWrongQuestion = myWrongQuestionService.getMyWrongQuestion(getCurUser().getId(),
					questionId);
			if (myWrongQuestion == null) {
				throw new MyException("参数错误：questionId");
			}

			// 错题已掌握
			myWrongQuestion.setState(1);
			myWrongQuestion.setUpdateUserId(getCurUser().getId());
			myWrongQuestion.setUpdateTime(new Date());
			myWrongQuestionService.updateById(myWrongQuestion);
			return PageResult.ok();
		} catch (MyException e) {
			log.error("我的错题已掌握错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("我的错题已掌握错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 我的错题试题列表
	 * 
	 * v1.0 zhanghc 2025年9月29日下午9:48:29
	 * 
	 * @return PageResult
	 */
	@RequestMapping("/question-list")
	public PageResult questionList() {
		try {
			List<MyWrongQuestion> myWrongQuestionList = myWrongQuestionService.getList(getCurUser().getId());
			return PageResultEx.ok().data(myWrongQuestionList.stream().map(myWrongQuestion -> {
				Map<String, Object> data = new HashMap<>();
				data.put("questionId", myWrongQuestion.getQuestionId());
				data.put("wrongNum", myWrongQuestion.getWrongNum());
				return data;
			}).collect(Collectors.toList()));
		} catch (MyException e) {
			log.error("我的错题试题列表错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("我的错题试题列表错误：", e);
			return PageResult.err();
		}
	}
}
