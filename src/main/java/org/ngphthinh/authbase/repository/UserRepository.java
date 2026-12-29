package org.ngphthinh.authbase.repository;

import org.ngphthinh.authbase.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.UUID;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, UUID> {
    boolean existsByEmailIgnoreCase(String email);
    Optional<User> findByEmailIgnoreCase(String email);

}
