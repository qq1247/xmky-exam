package com.wcpdoc.exam.api.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wcpdoc.core.controller.BaseController;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.core.entity.PageResult;
import com.wcpdoc.core.entity.PageResultEx;
import com.wcpdoc.core.exception.MyException;
import com.wcpdoc.exam.core.entity.MyComment;
import com.wcpdoc.exam.core.service.MyCommentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 评论控制层
 * 
 * v1.0 zhanghc 2025年12月3日上午9:39:51
 */
@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
@Slf4j
public class ApiCommentController extends BaseController {
	private final MyCommentService myCommentService;

	/**
	 * 评论列表
	 * 
	 * v1.0 chenyun 2021年8月31日上午9:54:28
	 * 
	 * @param pageIn
	 * @return PageResult
	 */
	@RequestMapping("/listpage")
	public PageResult listpage(PageIn pageIn) {
		try {
			PageOut pageOut = myCommentService.getListpage(pageIn);
			return PageResultEx.ok().data(pageOut);
		} catch (Exception e) {
			log.error("我的评论列表错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 我的评论删除
	 * 
	 * v1.0 chenyun 2021年8月31日上午9:54:28
	 * 
	 * @param id
	 * @return PageResult
	 */
	@RequestMapping("/del")
	public PageResult del(Integer id) {
		try {
			// 我的评论删除（级联删除回复）
			MyComment myComment = myCommentService.getById(id);
			myCommentService.del(id, myComment.getQuestionId());
			return PageResult.ok();
		} catch (MyException e) {
			log.error("我的评论删除错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("我的评论删除错误：", e);
			return PageResult.err();
		}
	}
}
