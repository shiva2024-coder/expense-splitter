package com.expensesplitter.service;

import com.expensesplitter.dto.CreateGroupRequest;
import com.expensesplitter.dto.GroupResponse;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.mapper.EntityMapper;
import com.expensesplitter.model.Group;
import com.expensesplitter.repository.GroupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final EntityMapper entityMapper;

    public GroupService(GroupRepository groupRepository, EntityMapper entityMapper) {
        this.groupRepository = groupRepository;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public GroupResponse createGroup(CreateGroupRequest request) {
        Group group = new Group();
        group.setName(request.getName());
        group.setDescription(request.getDescription());
        return entityMapper.toGroupResponse(groupRepository.save(group));
    }

    @Transactional(readOnly = true)
    public GroupResponse getGroup(Long groupId) {
        return entityMapper.toGroupResponse(findGroupOrThrow(groupId));
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> getAllGroups() {
        return groupRepository.findAll().stream()
                .map(entityMapper::toGroupResponse)
                .toList();
    }

    Group findGroupOrThrow(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + groupId));
    }
}
