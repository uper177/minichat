package com.example.minichat.repository;

import com.example.minichat.entity.Group;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupRepository extends JpaRepository<Group, Long> {
    Group findByName(String name);
    List<Group> findByCreator(String creator);
    List<Group> findByNameContaining(String name);
}
