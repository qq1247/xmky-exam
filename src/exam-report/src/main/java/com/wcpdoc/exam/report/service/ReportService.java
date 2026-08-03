package com.wcpdoc.exam.report.service;

import java.util.Map;

import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;

/**
 * 报表服务层接口
 * 
 * v1.0 zhanghc 2017年8月29日下午2:03:36
 */
public interface ReportService {

	/**
	 * 用户首页
	 * 
	 * v1.0 chenyun 2021年12月10日上午10:14:11
	 * @return Map<String,Object>
	 */
	Map<String, Object> userHome();
	
	/**
	 * 管理员首页
	 * 
	 * v1.0 chenyun 2021年12月10日上午10:14:11
	 * @return Map<String,Object>
	 */
	Map<String, Object> adminHome();
	
	/**
	 * 子管理员首页
	 * 
	 * v1.0 chenyun 2021年12月10日上午10:14:11
	 * @return Map<String,Object>
	 */
	Map<String, Object> subAdminHome();
	
	/**
	 * 阅卷用户首页
	 * 
	 * v1.0 chenyun 2021年12月10日上午10:14:11
	 * @return Map<String,Object>
	 */
	Map<String, Object> markUserHome();
	
	/**
	 * 试题统计
	 * 
	 * v1.0 chenyun 2021年12月15日下午1:47:12
	 * @param questionBankId
	 * @return Map<String, Object>
	 */
	Map<String, Object> questionStatis(Integer questionBankId);
	
	/**
	 * 考试统计
	 * 
	 * v1.0 chenyun 2021年12月15日下午1:47:12
	 * @param examId
	 * @return Map<String, Object>
	 */
	Map<String, Object> examStatis(Integer examId);
	
	/**
	 * 考试排名
	 * 
	 * v1.0 chenyun 2021年12月15日下午1:47:12
	 * @param pageIn
	 * @return PageOut
	 */
	PageOut examRankListpage(PageIn pageIn);
	
	/**
	 * 考试答题活跃度统计（含进入时间、交卷时间）
	 * 
	 * v1.0 zhanghc 2026年6月14日下午3:00:00
	 * @param examId 考试ID
	 * @return Map<String, Object> 包含时间标签、答题数量、进入人数、交卷人数的Map
	 */
	Map<String, Object> examAnswerStatis(Integer examId);

	/**
	 * 考试错题分页列表
	 * 
	 * v1.0 zhanghc 2026年8月2日下午3:00:00
	 * @param pageIn
	 * @return PageOut
	 */
	PageOut examWrongQuestionListpage(PageIn pageIn);
	
}
