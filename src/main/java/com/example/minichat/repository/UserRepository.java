package com.example.minichat.repository;

import com.example.minichat.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    List<User> findByIsOnlineTrue();
    List<User> findByIsBannedTrue();
    boolean existsByUsernameAndIsOnlineTrue(String username);
    boolean existsByUsernameAndIsBannedTrue(String username);
}
