package com.example.minichat.repository;

import com.example.minichat.entity.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {
    List<GroupMember> findByGroupId(Long groupId);
    List<GroupMember> findByUsername(String username);
    boolean existsByGroupIdAndUsername(Long groupId, String username);
    void deleteByGroupIdAndUsername(Long groupId, String username);
    void deleteByUsername(String username);
}
