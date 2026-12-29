package org.ngphthinh.authbase.repository;

import org.ngphthinh.authbase.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PermissionRepository extends JpaRepository<Permission, String> {
    @Query("select p.code from Role r join r.permissions p where r.code = :roleCode")
    List<String> findCodesByRoleCode(@Param("roleCode") String roleCode);
}
