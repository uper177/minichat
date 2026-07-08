package com.example.minichat.repository;

import com.example.minichat.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    List<User> findByOnlineTrue();
    List<User> findByBannedTrue();
    boolean existsByUsername(String username);
    boolean existsByUsernameAndOnlineTrue(String username);
    boolean existsByUsernameAndBannedTrue(String username);
    User findByUsername(String username);
}
