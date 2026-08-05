package com.wcpdoc.exam.core.dao;

import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.query.MPJQueryWrapper;
import com.wcpdoc.core.dao.RBaseDao;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.exam.core.entity.MyWrongQuestion;

/**
 * 我的错题数据访问层接口
 * 
 * v1.0 zhanghc 2025年9月26日下午9:51:28
 */
public interface MyWrongQuestionDao extends RBaseDao<MyWrongQuestion> {

	@Override
	default PageOut getListpage(PageIn pageIn) {
		Page<Map<String, Object>> page = selectJoinMapsPage(pageIn.toPage(), //
				new MPJQueryWrapper<MyWrongQuestion>().setAlias("MY_WRONG_QUESTION")//
						.select("MY_WRONG_QUESTION.ID",
								"USER.NAME AS USERNAME",
								"MY_WRONG_QUESTION.QUESTION_ID",
								"QUESTION.TITLE AS QUESTION_TITLE",
								"MY_WRONG_QUESTION.QUESTION_TYPE AS QUESTION_TYPE",
								"MY_WRONG_QUESTION.WRONG_NUM AS WRONG_NUM",
								"MY_WRONG_QUESTION.FIRST_WRONG_TIME AS FIRST_WRONG_TIME",
								"MY_WRONG_QUESTION.FIRST_WRONG_SOURCE AS FIRST_WRONG_SOURCE",
								"MY_WRONG_QUESTION.LAST_WRONG_TIME AS LAST_WRONG_TIME",
								"MY_WRONG_QUESTION.LAST_WRONG_SOURCE AS LAST_WRONG_SOURCE",
								"MY_WRONG_QUESTION.STATE")
						.leftJoin("EXM_QUESTION QUESTION ON MY_WRONG_QUESTION.QUESTION_ID = QUESTION.ID")//
						.leftJoin("SYS_USER USER ON MY_WRONG_QUESTION.USER_ID = USER.ID")//
						.eq(pageIn.hasParm("curUserId"), "MY_WRONG_QUESTION.USER_ID", pageIn.getParm("curUserId"))//
						.eq(pageIn.hasParm("state"), "MY_WRONG_QUESTION.STATE", pageIn.getParm("state"))//
						.like(pageIn.hasParm("questionTitle"), "QUESTION.TITLE", pageIn.getParm("questionTitle"))//
						.orderByDesc("MY_WRONG_QUESTION.STATE")//
						.orderByDesc("MY_WRONG_QUESTION.UPDATE_TIME"));//
		return new PageOut(page.getRecords(), page.getTotal());
	}

	/**
	 * 我的错题获取
	 * 
	 * v1.0 zhanghc 2025年9月26日下午10:34:46
	 * 
	 * @param userId
	 * @param questionId
	 * @return MyWrongQuestion
	 */
	default MyWrongQuestion getMyWrongQuestion(Integer userId, Integer questionId) {
		return selectOne(new LambdaQueryWrapper<MyWrongQuestion>().eq(MyWrongQuestion::getUserId, userId)
				.eq(MyWrongQuestion::getQuestionId, questionId));
	}

	/**
	 * 我的错题列表
	 * 
	 * v1.0 zhanghc 2025年9月27日上午12:07:46
	 * 
	 * @param userId
	 * @return List<MyWrongQuestion>
	 */
	default List<MyWrongQuestion> getList(Integer userId) {
		return selectList(new LambdaQueryWrapper<MyWrongQuestion>().eq(MyWrongQuestion::getUserId, userId)
				.eq(MyWrongQuestion::getState, 2));
	}

}
