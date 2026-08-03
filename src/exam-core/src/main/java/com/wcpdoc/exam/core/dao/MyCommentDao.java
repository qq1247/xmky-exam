package com.wcpdoc.exam.core.dao;

import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.query.MPJQueryWrapper;
import com.wcpdoc.core.dao.RBaseDao;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.exam.core.entity.MyComment;

/**
 * 我的评论数据访问层接口
 * 
 * v1.0 chenyun 2021年8月31日上午9:59:36
 */
public interface MyCommentDao extends RBaseDao<MyComment> {
	@Override
	default PageOut getListpage(PageIn pageIn) {
		Page<Map<String, Object>> page = selectJoinMapsPage(pageIn.toPage(), //
				new MPJQueryWrapper<MyComment>().setAlias("MY_COMMENT")//
						.leftJoin("SYS_USER USER ON MY_COMMENT.USER_ID = USER.ID")//
						.leftJoin("EXM_QUESTION QUESTION ON MY_COMMENT.QUESTION_ID = QUESTION.ID")//
						.leftJoin("SYS_USER REPLY_USER ON MY_COMMENT.REPLY_USER_ID = REPLY_USER.ID")//
						.select("MY_COMMENT.ID", "MY_COMMENT.CONTENT", "MY_COMMENT.LIKE_NUM", "MY_COMMENT.PARENT_ID",
								"MY_COMMENT.CREATE_TIME", "USER.NAME AS USER_NAME",
								"QUESTION.TITLE AS QUESTION_TITLE", "REPLY_USER.NAME AS REPLY_USER_NAME")//
						.like(pageIn.hasParm("userName"), "USER.NAME", pageIn.getParm("userName"))//
						.like(pageIn.hasParm("content"), "MY_COMMENT.CONTENT", pageIn.getParm("content"))//
						.like(pageIn.hasParm("questionTitle"), "QUESTION.TITLE", pageIn.getParm("questionTitle"))//
						.eq("MY_COMMENT.STATE", 1)// 只看有效数据
						.orderByDesc("MY_COMMENT.CREATE_TIME"));//​按创建时间倒序，最新在前
		return new PageOut(page.getRecords(), page.getTotal());
	}

	/**
	 * 评论列表
	 * 
	 * v1.0 zhanghc 2025年12月3日上午9:51:46
	 * 
	 * @param questionId
	 * @return List<MyComment>
	 */
	default List<MyComment> getList(Integer questionId) {
		return selectList(new LambdaQueryWrapper<MyComment>()//
				.eq(MyComment::getQuestionId, questionId)//
				.eq(MyComment::getState, 1)//
				.orderByDesc(MyComment::getCreateTime));
	}
}
