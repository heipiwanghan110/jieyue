package com.jieyue.ordercommission.salesgroupinfo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalesGroupInfoRepository extends JpaRepository<SalesGroupInfo, Long> {

    java.util.Optional<SalesGroupInfo> findByCompanyShortName(String companyShortName);

    boolean existsByCompanyShortName(String companyShortName);

    boolean existsByCompanyShortNameAndIdNot(String companyShortName, Long id);

    @Query("""
            SELECT s FROM SalesGroupInfo s
            WHERE (:companyShortName IS NULL OR :companyShortName = ''
                OR LOWER(s.companyShortName) LIKE LOWER(CONCAT('%', :companyShortName, '%')))
              AND (:groupLeader IS NULL OR :groupLeader = ''
                OR LOWER(s.groupLeader) LIKE LOWER(CONCAT('%', :groupLeader, '%')))
            ORDER BY s.id DESC
            """)
    Page<SalesGroupInfo> search(
            @Param("companyShortName") String companyShortName,
            @Param("groupLeader") String groupLeader,
            Pageable pageable
    );
}
