package com.bugflow.module.issue.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bugflow.module.issue.entity.Issue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface IssueMapper extends BaseMapper<Issue> {

    /**
     * 同一版本内取最大序号，用于生成工单编号。唯一索引 (version_id, seq_no) 兜底并发。
     */
    @Select("SELECT COALESCE(MAX(seq_no), 0) FROM issue WHERE version_id = #{versionId}")
    int maxSeqNo(@Param("versionId") Long versionId);
}
