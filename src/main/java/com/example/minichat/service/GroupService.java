package com.example.minichat.service;

import com.example.minichat.entity.Group;
import com.example.minichat.entity.GroupMember;
import com.example.minichat.repository.GroupMemberRepository;
import com.example.minichat.repository.GroupRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    public GroupService(GroupRepository groupRepository, GroupMemberRepository groupMemberRepository) {
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
    }

    public String createGroup(String name, String creator) {
        if (name == null || name.trim().isEmpty()) {
            return "群名称不能为空";
        }
        if (groupRepository.findByName(name) != null) {
            return "群名称已存在";
        }
        Group group = new Group();
        group.setName(name);
        group.setCreator(creator);
        Group saved = groupRepository.save(group);
        
        GroupMember member = new GroupMember();
        member.setGroupId(saved.getId());
        member.setUsername(creator);
        groupMemberRepository.save(member);
        
        return "SUCCESS_" + saved.getId();
    }

    public String joinGroup(Long groupId, String username) {
        if (!groupRepository.existsById(groupId)) {
            return "群不存在";
        }
        if (groupMemberRepository.existsByGroupIdAndUsername(groupId, username)) {
            return "已在该群中";
        }
        GroupMember member = new GroupMember();
        member.setGroupId(groupId);
        member.setUsername(username);
        groupMemberRepository.save(member);
        return "SUCCESS";
    }

    public void leaveGroup(Long groupId, String username) {
        groupMemberRepository.deleteByGroupIdAndUsername(groupId, username);
    }

    public boolean isMember(Long groupId, String username) {
        return groupMemberRepository.existsByGroupIdAndUsername(groupId, username);
    }

    public List<String> getGroupMembers(Long groupId) {
        List<String> members = new ArrayList<>();
        List<GroupMember> groupMembers = groupMemberRepository.findByGroupId(groupId);
        groupMembers.forEach(m -> members.add(m.getUsername()));
        return members;
    }

    public List<Group> getUserGroups(String username) {
        List<Group> groups = new ArrayList<>();
        List<GroupMember> members = groupMemberRepository.findByUsername(username);
        members.forEach(m -> groupRepository.findById(m.getGroupId()).ifPresent(groups::add));
        return groups;
    }

    public List<Group> searchGroups(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return groupRepository.findAll();
        }
        return groupRepository.findByNameContaining(keyword);
    }

    public Group getGroupById(Long groupId) {
        return groupRepository.findById(groupId).orElse(null);
    }

    public Group getGroupByName(String name) {
        return groupRepository.findByName(name);
    }

    public Map<String, Object> getGroupInfo(Long groupId) {
        Map<String, Object> info = new HashMap<>();
        Group group = groupRepository.findById(groupId).orElse(null);
        if (group != null) {
            info.put("id", group.getId());
            info.put("name", group.getName());
            info.put("creator", group.getCreator());
            info.put("members", getGroupMembers(groupId));
        }
        return info;
    }
}
