package com.wcpdoc.exam.core.dao;

import java.util.Map;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.query.MPJQueryWrapper;
import com.wcpdoc.core.dao.RBaseDao;
import com.wcpdoc.core.entity.PageIn;
import com.wcpdoc.core.entity.PageOut;
import com.wcpdoc.exam.core.entity.MySxe;

/**
 * 我的作弊数据访问层接口
 * 
 * v1.0 zhanghc 2025年3月16日上午11:21:42
 */
public interface MySxeDao extends RBaseDao<MySxe> {

	@Override
	default PageOut getListpage(PageIn pageIn) {
		Page<Map<String, Object>> page = selectJoinMapsPage(pageIn.toPage(), //
				new MPJQueryWrapper<MySxe>().setAlias("MY_SXE")//
						.innerJoin("SYS_USER USER ON MY_SXE.USER_ID = USER.ID")//
						.leftJoin("SYS_ORG ORG ON USER.ORG_ID = ORG.ID")//
						.select("MY_SXE.ID", "MY_SXE.TYPE", "MY_SXE.CONTENT", "MY_SXE.UPDATE_TIME",
								"USER.NAME AS USER_NAME", "USER.LOGIN_NAME AS LOGIN_NAME", "ORG.NAME AS ORG_NAME")//
						.eq("MY_SXE.EXAM_ID", pageIn.getParm("examId"))//
						.like(pageIn.hasParm("userName"), "USER.NAME", pageIn.getParm("userName"))//
						.orderByDesc("MY_SXE.UPDATE_TIME"));
		return new PageOut(page.getRecords(), page.getTotal());
	}
}
