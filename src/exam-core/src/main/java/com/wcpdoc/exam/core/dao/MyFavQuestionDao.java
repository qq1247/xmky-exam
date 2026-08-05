package com.wcpdoc.exam.core.dao;

import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.query.MPJQueryWrapper;
import com.wcpdoc.core.dao.RBaseDao;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.exam.core.entity.MyFavQuestion;

/**
 * 我的收藏试题数据访问层接口
 * 
 * v1.0 zhanghc 2025年9月26日下午9:51:28
 */
public interface MyFavQuestionDao extends RBaseDao<MyFavQuestion> {

	@Override
	default PageOut getListpage(PageIn pageIn) {
		Page<Map<String, Object>> page = selectJoinMapsPage(pageIn.toPage(), //
				new MPJQueryWrapper<MyFavQuestion>().setAlias("MY_FAV_QUESTION")//
						.select("MY_FAV_QUESTION.ID", //
								"MY_FAV_QUESTION.QUESTION_ID", //
								"QUESTION.TITLE AS QUESTION_TITLE", //
								"MY_FAV_QUESTION.QUESTION_TYPE AS QUESTION_TYPE", //
								"MY_FAV_QUESTION.FAV_TIME AS FAV_TIME", //
								"MY_FAV_QUESTION.FAV_SOURCE AS FAV_SOURCE")//
						.leftJoin("EXM_QUESTION QUESTION ON MY_FAV_QUESTION.QUESTION_ID = QUESTION.ID")//
						.eq(pageIn.hasParm("curUserId"), "MY_FAV_QUESTION.USER_ID", pageIn.getParm("curUserId"))//
						.like(pageIn.hasParm("questionTitle"), "QUESTION.TITLE",
								pageIn.getParm("questionTitle"))//
						.orderByDesc("MY_FAV_QUESTION.FAV_TIME"));//
		return new PageOut(page.getRecords(), page.getTotal());
	}

	/**
	 * 我的收藏试题获取
	 * 
	 * v1.0 zhanghc 2025年9月26日下午10:34:46
	 * 
	 * @param userId
	 * @param questionId
	 * @return MyFavQuestion
	 */
	default MyFavQuestion getMyFavQuestion(Integer userId, Integer questionId) {
		return selectOne(new LambdaQueryWrapper<MyFavQuestion>().eq(MyFavQuestion::getUserId, userId)
				.eq(MyFavQuestion::getQuestionId, questionId));
	}

	/**
	 * 我的收藏试题列表
	 * 
	 * v1.0 zhanghc 2025年9月27日上午12:32:00
	 * 
	 * @param userId
	 * @return List<MyFavQuestion>
	 */
	default List<MyFavQuestion> getList(Integer userId) {
		return selectList(new LambdaQueryWrapper<MyFavQuestion>().eq(MyFavQuestion::getUserId, userId));
	}
}
