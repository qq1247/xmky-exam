package com.wcpdoc.exam.core.service.impl;

import java.util.List;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import com.wcpdoc.core.dao.RBaseDao;
import com.wcpdoc.core.service.impl.BaseServiceImp;
import com.wcpdoc.exam.core.constant.ExamConstant;
import com.wcpdoc.exam.core.dao.MyExamQuestionDao;
import com.wcpdoc.exam.core.entity.MyExamQuestion;
import com.wcpdoc.exam.core.service.MyExamQuestionService;

import lombok.RequiredArgsConstructor;

/**
 * 我的试题服务层实现
 * 
 * v1.0 zhanghc 2017-06-19 16:28:29
 */
@Service
@RequiredArgsConstructor
public class MyExamQuestionServiceImpl extends BaseServiceImp<MyExamQuestion> implements MyExamQuestionService {
	private final MyExamQuestionDao myExamQuestionDao;

	@Override
	public RBaseDao<MyExamQuestion> getDao() {
		return myExamQuestionDao;
	}

	@Override
	public MyExamQuestion getMyQuestion(Integer examId, Integer userId, Integer questionId) {
		return myExamQuestionDao.getMyQuestion(examId, userId, questionId);
	}

	@Override
	public List<MyExamQuestion> getList(Integer examId, Integer userId) {
		return myExamQuestionDao.getList(examId, userId);
	}

	@Override
	@CacheEvict(value = ExamConstant.MYQUESTION_CACHE, allEntries = true)
	public void clear(Integer examId) {
		myExamQuestionDao.clear(examId);
	}

	@Override
	public List<Integer> getExamIdList(Integer questionId) {
		return myExamQuestionDao.getExamIdList(questionId);
	}
}
