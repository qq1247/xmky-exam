package com.wcpdoc.exam.core.service.impl;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import com.wcpdoc.base.util.CurLoginUserUtil;
import com.wcpdoc.core.dao.RBaseDao;
import com.wcpdoc.core.exception.MyException;
import com.wcpdoc.core.service.impl.BaseServiceImp;
import com.wcpdoc.core.util.BigDecimalUtil;
import com.wcpdoc.core.util.StringUtil;
import com.wcpdoc.core.util.ValidateUtil;
import com.wcpdoc.core.util.SpringUtil;
import com.wcpdoc.exam.core.constant.ExamConstant;
import com.wcpdoc.exam.core.dao.QuestionDao;
import com.wcpdoc.exam.core.entity.Exam;
import com.wcpdoc.exam.core.entity.Question;
import com.wcpdoc.exam.core.entity.QuestionAnswer;
import com.wcpdoc.exam.core.entity.QuestionBank;
import com.wcpdoc.exam.core.entity.QuestionOption;
import com.wcpdoc.exam.core.service.ExamCacheService;
import com.wcpdoc.exam.core.service.MyExamQuestionService;
import com.wcpdoc.exam.core.service.QuestionAnswerService;
import com.wcpdoc.exam.core.service.QuestionBankService;
import com.wcpdoc.exam.core.service.QuestionOptionService;
import com.wcpdoc.exam.core.service.QuestionService;
import com.wcpdoc.exam.core.util.QuestionBankUtil;
import com.wcpdoc.exam.core.util.QuestionUtil;
import com.wcpdoc.file.service.FileService;

import lombok.RequiredArgsConstructor;

/**
 * 试题服务层实现
 * 
 * v1.0 zhanghc 2017-05-07 14:56:29
 */
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl extends BaseServiceImp<Question> implements QuestionService {
	private final QuestionDao questionDao;
	private final QuestionBankService questionBankService;
	private final FileService fileService;
	private final ExamCacheService examCacheService;
	private final QuestionAnswerService questionAnswerService;
	private final QuestionOptionService questionOptionService;
	private final MyExamQuestionService myExamQuestionService;

	@Override
	public RBaseDao<Question> getDao() {
		return questionDao;
	}

	@Override
	public synchronized void add(Question question, List<String> options, List<String> answers,
			List<BigDecimal> scores) {
		// 数据校验
		QuestionBank questionBank = addValid0(question);
		addValid(question, options, answers, scores, questionBank);

		// 试题添加
		question.setCreateUserId(questionBank.getCreateUserId());// 如果是管理员添加子管理的题库，创建人还是子管理员（比如需要根据创建人查询自己的试题）；有读写权限可以给别的题库添加（多人维护一个题库）
		question.setUpdateTime(new Date());
		question.setUpdateUserId(getCurUser().getId());
		question.setState(1);
		save(question);

		// 答案添加
		addAnswer(question, answers, scores);

		// 选项添加
		addOption(question, options);

		// 附件保存
		addFile(question);

		// 题库数量更新
		questionBank.setQuestionNum(questionBank.getQuestionNum() + 1);
		if (QuestionUtil.hasObjective(question)) {
			questionBank.setObjectiveNum(questionBank.getObjectiveNum() + 1);
		} else if (QuestionUtil.hasSubjective(question)) {
			questionBank.setSubjectiveNum(questionBank.getSubjectiveNum() + 1);
		}

		if (QuestionUtil.hasSingleChoice(question)) {
			questionBank.setSingleNum(questionBank.getSingleNum() + 1);
		} else if (QuestionUtil.hasMultipleChoice(question)) {
			questionBank.setMultipleNum(questionBank.getMultipleNum() + 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasObjective(question)) {
			questionBank.setFillBlankObjNum(questionBank.getFillBlankObjNum() + 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasSubjective(question)) {
			questionBank.setFillBlankSubNum(questionBank.getFillBlankSubNum() + 1);
		} else if (QuestionUtil.hasJudge(question)) {
			questionBank.setJudgeNum(questionBank.getJudgeNum() + 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasObjective(question)) {
			questionBank.setQaObjNum(questionBank.getQaObjNum() + 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasSubjective(question)) {
			questionBank.setQaSubNum(questionBank.getQaSubNum() + 1);
		}
		questionBankService.updateById(questionBank);
	}

	@Override
	@Caching(evict = { //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_KEY_PRE + "#question.id"), //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_OPTION_KEY_PRE
					+ "#question.id"), //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_ANSWER_KEY_PRE
					+ "#question.id"),//
	})
	public synchronized void update(Question question, List<String> options, List<String> answers,
			List<BigDecimal> scores) {
		// 数据校验
		QuestionBank questionBank = updateValie0(question);
		addValid(question, options, answers, scores, questionBank);

		// 试题修改
		Question entity = examCacheService.getQuestion(question.getId());
		Integer oldMarkType = entity.getMarkType();

		entity.setTitle(question.getTitle());
		entity.setImgFileIds(question.getImgFileIds());
		entity.setVideoFileId(question.getVideoFileId());
		entity.setMarkType(question.getMarkType());
		entity.setScore(question.getScore());
		// entity.setType(question.getType());// 类型不能改
		// entity.setState(question.getState());// 状态不能改
		entity.setMarkOptions(question.getMarkOptions());
		entity.setAnalysis(question.getAnalysis());
		entity.setUpdateTime(new Date());
		entity.setUpdateUserId(getCurUser().getId());
		updateById(entity);

		// 答案修改
		updateAnswer(question, answers, scores);

		// 选项修改
		updateOption(question, options);

		// 附件保存
		addFile(question);

		// 题库数量更新
		if (oldMarkType.intValue() != entity.getMarkType().intValue()) {
			if (QuestionUtil.hasObjective(entity)) {
				questionBank.setObjectiveNum(questionBank.getObjectiveNum() + 1);
				questionBank.setSubjectiveNum(questionBank.getSubjectiveNum() - 1);
			} else if (QuestionUtil.hasSubjective(entity)) {
				questionBank.setSubjectiveNum(questionBank.getSubjectiveNum() + 1);
				questionBank.setObjectiveNum(questionBank.getObjectiveNum() - 1);
			}

			if (QuestionUtil.hasFillBlank(entity)) {
				if (QuestionUtil.hasObjective(entity)) {
					questionBank.setFillBlankObjNum(questionBank.getFillBlankObjNum() + 1);
					questionBank.setFillBlankSubNum(questionBank.getFillBlankSubNum() - 1);
				} else if (QuestionUtil.hasSubjective(entity)) {
					questionBank.setFillBlankSubNum(questionBank.getFillBlankSubNum() + 1);
					questionBank.setFillBlankObjNum(questionBank.getFillBlankObjNum() - 1);
				}
			}
			if (QuestionUtil.hasQA(entity)) {
				if (QuestionUtil.hasObjective(entity)) {
					questionBank.setQaObjNum(questionBank.getQaObjNum() + 1);
					questionBank.setQaSubNum(questionBank.getQaSubNum() - 1);
				} else if (QuestionUtil.hasSubjective(entity)) {
					questionBank.setQaSubNum(questionBank.getQaSubNum() + 1);
					questionBank.setQaObjNum(questionBank.getQaObjNum() - 1);
				}
			}

			questionBankService.updateById(questionBank);
		}
	}

	@Override
	@Caching(evict = { //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_KEY_PRE + "#id"), //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_OPTION_KEY_PRE + "#id"), //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_ANSWER_KEY_PRE + "#id"),//
	})
	public synchronized void del(Integer id) {
		// 数据校验
		QuestionBank questionBank = delValid(id);

		// 试题删除
		Question question = examCacheService.getQuestion(id);
		question.setState(0);
		question.setUpdateTime(new Date());
		question.setUpdateUserId(getCurUser().getId());
		updateById(question);

		// 题库数量更新
		questionBank.setQuestionNum(questionBank.getQuestionNum() - 1);
		if (QuestionUtil.hasObjective(question)) {
			questionBank.setObjectiveNum(questionBank.getObjectiveNum() - 1);
		} else if (QuestionUtil.hasSubjective(question)) {
			questionBank.setSubjectiveNum(questionBank.getSubjectiveNum() - 1);
		}

		if (QuestionUtil.hasSingleChoice(question)) {
			questionBank.setSingleNum(questionBank.getSingleNum() - 1);
		} else if (QuestionUtil.hasMultipleChoice(question)) {
			questionBank.setMultipleNum(questionBank.getMultipleNum() - 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasObjective(question)) {
			questionBank.setFillBlankObjNum(questionBank.getFillBlankObjNum() - 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasSubjective(question)) {
			questionBank.setFillBlankSubNum(questionBank.getFillBlankSubNum() - 1);
		} else if (QuestionUtil.hasJudge(question)) {
			questionBank.setJudgeNum(questionBank.getJudgeNum() - 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasObjective(question)) {
			questionBank.setQaObjNum(questionBank.getQaObjNum() - 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasSubjective(question)) {
			questionBank.setQaSubNum(questionBank.getQaSubNum() - 1);
		}
		questionBankService.updateById(questionBank);
	}

	@Override
	public synchronized void copy(Integer id) throws Exception {
		// 数据校验
		QuestionBank questionBank = copyValid(id);

		// 试题复制
		Question question = examCacheService.getQuestion(id);
		Question questionNew = new Question();
		BeanUtils.copyProperties(question, questionNew);
		// questionOfCopy.setState(2);
		questionNew.setTitle(questionNew.getTitle() + "【复制】");
		questionNew.setId(null);
		questionNew.setUpdateTime(new Date());
		questionNew.setUpdateUserId(getCurUser().getId());
		questionNew.setImgFileIds(questionNew.getImgFileIds().stream().map(fileId -> fileService.copyFile(fileId))
				.collect(Collectors.toList()));
		if (ValidateUtil.isValid(questionNew.getVideoFileId())) {
			questionNew.setVideoFileId(fileService.copyFile(questionNew.getVideoFileId()));
		}

		save(questionNew);

		// 答案复制
		List<QuestionAnswer> questionAnswerList = examCacheService.getQuestionAnswerList(question.getId());
		for (QuestionAnswer questionAnswer : questionAnswerList) {
			QuestionAnswer questionAnswerNew = new QuestionAnswer();
			BeanUtils.copyProperties(questionAnswer, questionAnswerNew);
			questionAnswerNew.setId(null);
			questionAnswerNew.setQuestionId(questionNew.getId());
			questionAnswerService.save(questionAnswerNew);
		}

		// 选项复制
		if (QuestionUtil.hasSingleChoice(question) || QuestionUtil.hasMultipleChoice(question)) {
			List<QuestionOption> questionOptionList = examCacheService.getQuestionOptionList(question.getId());
			for (QuestionOption questionOption : questionOptionList) {
				QuestionOption questionOptionNew = new QuestionOption();
				BeanUtils.copyProperties(questionOption, questionOptionNew);
				questionOptionNew.setId(null);
				questionOptionNew.setQuestionId(questionNew.getId());
				questionOptionService.save(questionOptionNew);
			}
		}

		// 题库数量更新
		questionBank.setQuestionNum(questionBank.getQuestionNum() + 1);
		if (QuestionUtil.hasObjective(question)) {
			questionBank.setObjectiveNum(questionBank.getObjectiveNum() + 1);
		} else if (QuestionUtil.hasSubjective(question)) {
			questionBank.setSubjectiveNum(questionBank.getSubjectiveNum() + 1);
		}

		if (QuestionUtil.hasSingleChoice(question)) {
			questionBank.setSingleNum(questionBank.getSingleNum() + 1);
		} else if (QuestionUtil.hasMultipleChoice(question)) {
			questionBank.setMultipleNum(questionBank.getMultipleNum() + 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasObjective(question)) {
			questionBank.setFillBlankObjNum(questionBank.getFillBlankObjNum() + 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasSubjective(question)) {
			questionBank.setFillBlankSubNum(questionBank.getFillBlankSubNum() + 1);
		} else if (QuestionUtil.hasJudge(question)) {
			questionBank.setJudgeNum(questionBank.getJudgeNum() + 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasObjective(question)) {
			questionBank.setQaObjNum(questionBank.getQaObjNum() + 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasSubjective(question)) {
			questionBank.setQaSubNum(questionBank.getQaSubNum() + 1);
		}
		questionBankService.updateById(questionBank);
	}

	@Override
	@Caching(evict = { //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_KEY_PRE + "#id"), //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_OPTION_KEY_PRE + "#id"), //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_ANSWER_KEY_PRE + "#id"),//
	})
	public synchronized void move(Integer id, Integer questionBankId) {
		// 数据校验
		QuestionBank sourceQuestionBank = moveValid0(id, questionBankId);
		QuestionBank destQuestionBank = moveValid(id, questionBankId);

		// 移动
		Question question = examCacheService.getQuestion(id);

		question.setQuestionBankId(destQuestionBank.getId());
		question.setCreateUserId(destQuestionBank.getCreateUserId());// 不要用当前用户ID，可能是管理员操作
		question.setUpdateTime(new Date());
		question.setUpdateUserId(getCurUser().getId()); // 保留移动前的
		updateById(question);

		// 目标题库数量更新
		destQuestionBank.setQuestionNum(destQuestionBank.getQuestionNum() + 1);
		if (QuestionUtil.hasObjective(question)) {
			destQuestionBank.setObjectiveNum(destQuestionBank.getObjectiveNum() + 1);
		} else if (QuestionUtil.hasSubjective(question)) {
			destQuestionBank.setSubjectiveNum(destQuestionBank.getSubjectiveNum() + 1);
		}
		if (QuestionUtil.hasSingleChoice(question)) {
			destQuestionBank.setSingleNum(destQuestionBank.getSingleNum() + 1);
		} else if (QuestionUtil.hasMultipleChoice(question)) {
			destQuestionBank.setMultipleNum(destQuestionBank.getMultipleNum() + 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasObjective(question)) {
			destQuestionBank.setFillBlankObjNum(destQuestionBank.getFillBlankObjNum() + 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasSubjective(question)) {
			destQuestionBank.setFillBlankSubNum(destQuestionBank.getFillBlankSubNum() + 1);
		} else if (QuestionUtil.hasJudge(question)) {
			destQuestionBank.setJudgeNum(destQuestionBank.getJudgeNum() + 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasObjective(question)) {
			destQuestionBank.setQaObjNum(destQuestionBank.getQaObjNum() + 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasSubjective(question)) {
			destQuestionBank.setQaSubNum(destQuestionBank.getQaSubNum() + 1);
		}
		questionBankService.updateById(destQuestionBank);

		// 源题库数量更新
		sourceQuestionBank.setQuestionNum(sourceQuestionBank.getQuestionNum() - 1);
		if (QuestionUtil.hasObjective(question)) {
			sourceQuestionBank.setObjectiveNum(sourceQuestionBank.getObjectiveNum() - 1);
		} else if (QuestionUtil.hasSubjective(question)) {
			sourceQuestionBank.setSubjectiveNum(sourceQuestionBank.getSubjectiveNum() - 1);
		}
		if (QuestionUtil.hasSingleChoice(question)) {
			sourceQuestionBank.setSingleNum(sourceQuestionBank.getSingleNum() - 1);
		} else if (QuestionUtil.hasMultipleChoice(question)) {
			sourceQuestionBank.setMultipleNum(sourceQuestionBank.getMultipleNum() - 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasObjective(question)) {
			sourceQuestionBank.setFillBlankObjNum(sourceQuestionBank.getFillBlankObjNum() - 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasSubjective(question)) {
			sourceQuestionBank.setFillBlankSubNum(sourceQuestionBank.getFillBlankSubNum() - 1);
		} else if (QuestionUtil.hasJudge(question)) {
			sourceQuestionBank.setJudgeNum(sourceQuestionBank.getJudgeNum() - 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasObjective(question)) {
			sourceQuestionBank.setQaObjNum(sourceQuestionBank.getQaObjNum() - 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasSubjective(question)) {
			sourceQuestionBank.setQaSubNum(sourceQuestionBank.getQaSubNum() - 1);
		}
		questionBankService.updateById(sourceQuestionBank);
	}

	@Override
	@Caching(evict = { //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_KEY_PRE + "#id"), //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_OPTION_KEY_PRE + "#id"), //
			@CacheEvict(value = ExamConstant.QUESTION_CACHE, key = ExamConstant.QUESTION_ANSWER_KEY_PRE + "#id"),//
	})
	public synchronized void restore(Integer id) {
		// 数据校验
		if (!ValidateUtil.isValid(id)) {
			throw new MyException("参数错误：id");
		}
		Question question = examCacheService.getQuestion(id);
		if (question.getState() != 0) {
			throw new MyException("试题未删除");
		}
		QuestionBank questionBank = questionBankService.getById(question.getQuestionBankId());
		if (!(CurLoginUserUtil.isSelf(question.getCreateUserId()) || CurLoginUserUtil.isAdmin()
				|| QuestionBankUtil.hasWrite(questionBank))) {
			throw new MyException("无操作权限");
		}

		// 试题恢复
		question.setState(1);
		question.setUpdateTime(new Date());
		question.setUpdateUserId(getCurUser().getId());
		updateById(question);

		// 题库数量更新
		questionBank.setQuestionNum(questionBank.getQuestionNum() + 1);
		if (QuestionUtil.hasObjective(question)) {
			questionBank.setObjectiveNum(questionBank.getObjectiveNum() + 1);
		} else if (QuestionUtil.hasSubjective(question)) {
			questionBank.setSubjectiveNum(questionBank.getSubjectiveNum() + 1);
		}

		if (QuestionUtil.hasSingleChoice(question)) {
			questionBank.setSingleNum(questionBank.getSingleNum() + 1);
		} else if (QuestionUtil.hasMultipleChoice(question)) {
			questionBank.setMultipleNum(questionBank.getMultipleNum() + 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasObjective(question)) {
			questionBank.setFillBlankObjNum(questionBank.getFillBlankObjNum() + 1);
		} else if (QuestionUtil.hasFillBlank(question) && QuestionUtil.hasSubjective(question)) {
			questionBank.setFillBlankSubNum(questionBank.getFillBlankSubNum() + 1);
		} else if (QuestionUtil.hasJudge(question)) {
			questionBank.setJudgeNum(questionBank.getJudgeNum() + 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasObjective(question)) {
			questionBank.setQaObjNum(questionBank.getQaObjNum() + 1);
		} else if (QuestionUtil.hasQA(question) && QuestionUtil.hasSubjective(question)) {
			questionBank.setQaSubNum(questionBank.getQaSubNum() + 1);
		}
		questionBankService.updateById(questionBank);
	}

	@Override
	public List<Question> getListByDel() {
		return questionDao.getListByDel();
	}

	@Override
	public List<Question> getList(Integer questionBankId) {
		return questionDao.getList(questionBankId);
	}

	@Override
	public synchronized void clear(Integer questionBankId) {
		// 数据校验
		if (!ValidateUtil.isValid(questionBankId)) {
			throw new MyException("参数错误：questionBankId");
		}
		// 题库清空
		List<Question> questionList = getList(questionBankId);
		for (Question question : questionList) {
			SpringUtil.getBean(QuestionService.class).del(question.getId());// 通过代理调用，缓存注解才生效
		}
	}

	private QuestionBank addValid0(Question question) {
		if (!ValidateUtil.isValid(question.getQuestionBankId())) {
			throw new MyException("参数错误：questionBankId");
		}
		return questionBankService.getById(question.getQuestionBankId());
	}

	private void addAnswer(Question question, List<String> answers, List<BigDecimal> scores) {
		if (QuestionUtil.hasSingleChoice(question) || QuestionUtil.hasJudge(question)) {
			QuestionAnswer questionAnswer = new QuestionAnswer();
			questionAnswer.setAnswer(answers.get(0));
			questionAnswer.setScore(null);
			questionAnswer.setQuestionId(question.getId());
			questionAnswer.setNo(1);
			questionAnswerService.save(questionAnswer);
		} else if ((QuestionUtil.hasQA(question) && QuestionUtil.hasSubjective(question))) {// 答案有逗号，接收参数会分隔，这里合并一下
			QuestionAnswer questionAnswer = new QuestionAnswer();
			questionAnswer.setAnswer(StringUtil.join(answers, ","));
			questionAnswer.setScore(null);
			questionAnswer.setQuestionId(question.getId());
			questionAnswer.setNo(1);
			questionAnswerService.save(questionAnswer);
		} else if (QuestionUtil.hasMultipleChoice(question)) {
			QuestionAnswer questionAnswer = new QuestionAnswer();
			Collections.sort(answers);// 页面前选b在选a，传值为ba，排序后在保存
			questionAnswer.setAnswer(StringUtil.join(answers, ","));
			questionAnswer.setScore(scores.get(0));
			questionAnswer.setQuestionId(question.getId());
			questionAnswer.setNo(1);
			questionAnswerService.save(questionAnswer);
		} else if (QuestionUtil.hasFillBlank(question)
				|| (QuestionUtil.hasQA(question) && QuestionUtil.hasObjective(question))) {
			for (int i = 0; i < answers.size(); i++) {
				QuestionAnswer questionAnswer = new QuestionAnswer();
				questionAnswer.setAnswer(answers.get(i));
				questionAnswer.setScore(scores.get(i));
				questionAnswer.setQuestionId(question.getId());
				questionAnswer.setNo(i + 1);
				questionAnswerService.save(questionAnswer);
			}
		}
	}

	private void updateAnswer(Question question, List<String> answers, List<BigDecimal> scores) {
		List<QuestionAnswer> questionAnswerList = examCacheService.getQuestionAnswerList(question.getId());
		for (QuestionAnswer questionAnswer : questionAnswerList) {
			questionAnswerService.removeById(questionAnswer.getId());
		}

		addAnswer(question, answers, scores);
	}

	private void addOption(Question question, List<String> options) {
		if (QuestionUtil.hasSingleChoice(question) || QuestionUtil.hasMultipleChoice(question)) {
			for (int i = 0; i < options.size(); i++) {
				QuestionOption questionOption = new QuestionOption();
				questionOption.setQuestionId(question.getId());
				questionOption.setOptions(options.get(i));
				questionOption.setNo(i + 1);
				questionOptionService.save(questionOption);
			}
		}
	}

	private void updateOption(Question question, List<String> options) {
		if (!(QuestionUtil.hasSingleChoice(question) || QuestionUtil.hasMultipleChoice(question))) {
			return;
		}
		List<QuestionOption> questionOptionList = examCacheService.getQuestionOptionList(question.getId());
		for (QuestionOption questionOption : questionOptionList) {
			questionOptionService.removeById(questionOption.getId());
		}
		addOption(question, options);
	}

	private void addFile(Question question) {
		if (ValidateUtil.isValid(question.getImgFileIds())) {
			question.getImgFileIds().forEach(fileId -> fileService.upload(fileId));
		}
		if (ValidateUtil.isValid(question.getVideoFileId())) {
			fileService.upload(question.getVideoFileId());
		}
	}

	private void addValid(Question question, List<String> options, List<String> answers, List<BigDecimal> scores,
			QuestionBank questionBank) {
		if (!(CurLoginUserUtil.isSelf(questionBank.getCreateUserId()) || CurLoginUserUtil.isAdmin()
				|| QuestionBankUtil.hasWrite(questionBank))) {// 子管理可以改自己创建的题库，管理员可以改所有子管理的题库
			throw new MyException("无操作权限");
		}

		if (!ValidateUtil.isValid(question.getType())) {
			throw new MyException("参数错误：type");
		}
		if (!ValidateUtil.isValid(question.getTitle())) {
			throw new MyException("参数错误：title");
		}
		if (!ValidateUtil.isValid(answers)) {
			throw new MyException("参数错误：answers");
		}
		if (!ValidateUtil.isValid(question.getScore())) {
			throw new MyException("参数错误：score");
		}

		if (QuestionUtil.hasSingleChoice(question)) {// 如果是单选
			if (question.getMarkType() != 1) {
				throw new MyException("参数错误：markType");
			}
			if (ValidateUtil.isValid(question.getMarkOptions())) {
				throw new MyException("参数错误：markOptions");
			}
			if (!ValidateUtil.isValid(options)) {
				throw new MyException("参数错误：options");
			}
			if (options.size() < 2) {
				throw new MyException("参数错误：options长度小于2");
			}
			if (answers.size() != 1) {
				throw new MyException("参数错误：answers");
			}
			if (!"ABCDEFG".contains(answers.get(0))) {
				throw new MyException("参数错误：answer");
			}
			int answerIndex = answers.get(0).getBytes()[0] - 65;
			if (options.size() < answerIndex + 1) {// 总共四个选项，答案是E就是有问题的
				throw new MyException("选项和答案不匹配");
			}
			if (ValidateUtil.isValid(scores)) {
				throw new MyException("参数错误：scores");
			}
		} else if (QuestionUtil.hasMultipleChoice(question)) {// 如果是多选
			if (question.getMarkType() != 1) {
				throw new MyException("参数错误：markType");
			}
			if (ValidateUtil.isValid(question.getMarkOptions())) {
				throw new MyException("参数错误：markOptions");
			}
			if (!ValidateUtil.isValid(options)) {
				throw new MyException("参数错误：options");
			}
			if (options.size() < 2) {
				throw new MyException("参数错误：options长度小于2");
			}
			if (answers.size() < 2) { // 最少两个答案
				throw new MyException("参数错误：answers最少两个答案");
			}
			for (int i = 0; i < answers.size(); i++) {
				if (!"ABCDEFG".contains(answers.get(i))) {
					throw new MyException("参数错误：answers");
				}
				int answerIndex = answers.get(i).getBytes()[0] - 65;
				if (options.size() < answerIndex + 1) {// 总共四个选项，答案包含E就是有问题的
					throw new MyException("选项和答案不匹配");
				}
			}
			if (scores.size() != 1) {
				throw new MyException("参数错误：scores");
			}
			if (BigDecimalUtil.newInstance(question.getScore()).sub(scores.get(0)).getResult().doubleValue() <= 0) {
				throw new MyException("漏选分数大于试题分数");
			}
		} else if (QuestionUtil.hasFillBlank(question)) {
			if (question.getMarkType() != 1 && question.getMarkType() != 2) {
				throw new MyException("参数错误：markType");
			}
			if (ValidateUtil.isValid(options)) {
				throw new MyException("参数错误：options");
			}
			int fillBlankNum = QuestionUtil.getFillBlankNum(question.getTitle());
			if (fillBlankNum == 0) {
				throw new MyException("最少1个填空");
			}
			if (fillBlankNum > 20) {
				throw new MyException("最多20个填空");
			}
			if (fillBlankNum != answers.size()) {
				throw new MyException("填空和答案数量不匹配");
			}

			if (QuestionUtil.hasObjective(question)) {
				if (ValidateUtil.isValid(question.getMarkOptions())) {
					if (question.getMarkOptions().size() > 2) {
						throw new MyException("参数错误：scoreOption");
					}
					for (Integer markOption : question.getMarkOptions()) {
						if (markOption != 2 && markOption != 3) {// 分值选项（2：答案无顺序；3：不区分大小写；)
							throw new MyException("参数错误：scoreOption");
						}
					}
				}

				if (!ValidateUtil.isValid(scores)) {
					throw new MyException("参数错误：scores");
				}
				if (scores.size() != answers.size()) {
					throw new MyException("答案和分数不匹配");
				}

				BigDecimalUtil totalScore = BigDecimalUtil.newInstance(BigDecimal.ZERO);
				for (BigDecimal answerScore : scores) {
					totalScore.add(answerScore);
				}
				if (totalScore.sub(question.getScore()).getResult().doubleValue() != 0) {
					throw new MyException("单项分值合计和总分数不匹配");
				}
			}
			if (QuestionUtil.hasSubjective(question)) {
				if (ValidateUtil.isValid(question.getMarkOptions())) {
					throw new MyException("参数错误：scoreOption");
				}
				// if (ValidateUtil.isValid(scores)) {
				// throw new MyException("参数错误：scores");
				// } // 主观填空允许有子分数
			}
		} else if (QuestionUtil.hasJudge(question)) {
			if (question.getMarkType() != 1) {
				throw new MyException("参数错误：markType");
			}
			if (ValidateUtil.isValid(question.getMarkOptions())) {
				throw new MyException("参数错误：markOptions");
			}
			if (ValidateUtil.isValid(options)) {
				throw new MyException("参数错误：options");
			}
			if (answers.size() != 1) {
				throw new MyException("参数错误：answers");
			}

			if (!"对是√否错×".contains(answers.get(0))) {
				throw new MyException("参数错误：answers");
			}

			if (ValidateUtil.isValid(scores)) {
				throw new MyException("参数错误：scores");
			}
		} else if (QuestionUtil.hasQA(question)) {
			if (question.getMarkType() != 1 && question.getMarkType() != 2) {
				throw new MyException("参数错误：markType");
			}
			if (ValidateUtil.isValid(options)) {
				throw new MyException("参数错误：options");
			}
			if (QuestionUtil.hasObjective(question)) {
				if (ValidateUtil.isValid(question.getMarkOptions())) {
					if (question.getMarkOptions().size() != 1) {
						throw new MyException("参数错误：scoreOption");
					}
					for (Integer scoreOption : question.getMarkOptions()) {
						if (scoreOption != 3) {// 分值选项（1：漏选得分；2：答案无顺序；3：不区分大小写；)
							throw new MyException("参数错误：scoreOption");
						}
					}
				}

				if (!ValidateUtil.isValid(scores)) {
					throw new MyException("参数错误：scores");
				}
				if (scores.size() != answers.size()) {
					throw new MyException("答案和分数不匹配");
				}

				BigDecimalUtil totalScore = BigDecimalUtil.newInstance(BigDecimal.ZERO);
				for (BigDecimal answerScore : scores) {
					totalScore.add(answerScore);
				}
				if (totalScore.sub(question.getScore()).getResult().doubleValue() != 0) {
					throw new MyException("单项分值合计和总分数不匹配");
				}
			}
			if (QuestionUtil.hasSubjective(question)) {
				if (ValidateUtil.isValid(question.getMarkOptions())) {
					throw new MyException("参数错误：scoreOption");
				}
				if (ValidateUtil.isValid(scores)) {
					throw new MyException("参数错误：scores");
				}
			}
		}
	}

	private QuestionBank updateValie0(Question question) {
		Question entity = examCacheService.getQuestion(question.getId());
		if (entity.getType() != question.getType()) {
			throw new MyException("类型不能修改");
		}
		if (entity.getState() == 0) {
			throw new MyException("已删除");
		}

		List<Integer> examIdList = myExamQuestionService.getExamIdList(question.getId());
		if (ValidateUtil.isValid(examIdList)) {
			Exam exam = examCacheService.getExam(examIdList.get(0));
			throw new MyException(String.format("试题已被【%s】考试使用", exam.getName()));
		}

		return questionBankService.getById(entity.getQuestionBankId());
	}

	private QuestionBank delValid(Integer id) {
		if (!ValidateUtil.isValid(id)) {
			throw new MyException("参数错误：id");
		}
		Question question = examCacheService.getQuestion(id);
		QuestionBank questionBank = questionBankService.getById(question.getQuestionBankId());
		if (!(CurLoginUserUtil.isSelf(question.getCreateUserId()) || CurLoginUserUtil.isAdmin()
				|| QuestionBankUtil.hasWrite(questionBank))) {
			throw new MyException("无操作权限");
		}
		return questionBankService.getById(question.getQuestionBankId());
	}

	private QuestionBank copyValid(Integer id) {
		Question question = examCacheService.getQuestion(id);
		QuestionBank questionBank = questionBankService.getById(question.getQuestionBankId());
		if (!(CurLoginUserUtil.isSelf(questionBank.getCreateUserId()) || CurLoginUserUtil.isAdmin()
				|| QuestionBankUtil.hasWrite(questionBank))) {
			throw new MyException("无操作权限");
		}
		return questionBankService.getById(question.getQuestionBankId());
	}

	private QuestionBank moveValid0(Integer id, Integer questionBankId) {
		if (!ValidateUtil.isValid(id)) {
			throw new MyException("参数错误：id");
		}
		if (!ValidateUtil.isValid(questionBankId)) {
			throw new MyException("参数错误：questionBankId");
		}

		Question question = examCacheService.getQuestion(id);
		// if (!(CurLoginUserUtil.isSelf(question.getCreateUserId()) ||
		// CurLoginUserUtil.isAdmin())) {
		// throw new MyException("无操作权限");
		// }
		QuestionBank sourceQuestionBank = questionBankService.getById(question.getQuestionBankId());
		if (!(CurLoginUserUtil.isSelf(sourceQuestionBank.getCreateUserId()) || CurLoginUserUtil.isAdmin()
				|| QuestionBankUtil.hasWrite(sourceQuestionBank))) {
			throw new MyException("无操作权限");
		}
		return sourceQuestionBank;

	}

	private QuestionBank moveValid(Integer id, Integer questionBankId) {
		QuestionBank targetQuestionBank = questionBankService.getById(questionBankId);
		if (!(CurLoginUserUtil.isSelf(targetQuestionBank.getCreateUserId()) || CurLoginUserUtil.isAdmin()
				|| QuestionBankUtil.hasWrite(targetQuestionBank))) {
			throw new MyException("无操作权限");
		}
		return targetQuestionBank;
	}
}