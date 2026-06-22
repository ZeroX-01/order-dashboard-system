package com.example.orderdashboard.repository;

import com.example.orderdashboard.model.AnomalyRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface AnomalyRecordRepository extends JpaRepository<AnomalyRecord, Long>, JpaSpecificationExecutor<AnomalyRecord> {

    /** 统计指定状态的异常数量 */
    long countByStatus(String status);

    /** 检查某日某类型是否已有异常记录（避免重复检测） */
    boolean existsByAnomalyTypeAndRelatedDate(String anomalyType, LocalDate relatedDate);

    /** 按日期范围查询异常记录 */
    List<AnomalyRecord> findByRelatedDateBetweenOrderByRelatedDateDesc(LocalDate start, LocalDate end);

    /** 查询最近N天的异常记录 */
    @Query("SELECT r FROM AnomalyRecord r WHERE r.relatedDate >= :startDate ORDER BY r.relatedDate DESC")
    List<AnomalyRecord> findRecentRecords(@Param("startDate") LocalDate startDate);

    /** 查询所有已处理记录（用于计算平均处理时长） */
    @Query("SELECT r FROM AnomalyRecord r WHERE r.status = 'HANDLED' AND r.handleTime IS NOT NULL")
    List<AnomalyRecord> findAllHandledRecords();

    /** 按异常类型统计数量 */
    @Query("SELECT r.anomalyType, r.anomalyTypeName, COUNT(r) FROM AnomalyRecord r GROUP BY r.anomalyType, r.anomalyTypeName")
    List<Object[]> countByAnomalyType();

    /** 按日期统计异常数量（趋势图用） */
    @Query("SELECT r.relatedDate, COUNT(r) FROM AnomalyRecord r " +
           "WHERE r.relatedDate >= :startDate GROUP BY r.relatedDate ORDER BY r.relatedDate")
    List<Object[]> countByDateTrend(@Param("startDate") LocalDate startDate);

    /** 按状态统计 */
    @Query("SELECT r.status, COUNT(r) FROM AnomalyRecord r GROUP BY r.status")
    List<Object[]> countByStatusGroup();
}
