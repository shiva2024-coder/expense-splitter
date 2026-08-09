package com.expensesplitter.service;

import com.expensesplitter.currency.CurrencySupport;
import com.expensesplitter.dto.CreateGroupRequest;
import com.expensesplitter.dto.GroupResponse;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.transformer.EntityTransformer;
import com.expensesplitter.model.Group;
import com.expensesplitter.repository.GroupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service for managing expense groups.
 * <p>
 * Handles group creation and retrieval, and exposes an internal lookup helper
 * used by other services to validate that a group exists before operating on
 * its members or expenses.
 */
@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final EntityTransformer entityTransformer;

    /**
     * Creates the service with required dependencies.
     *
     * @param groupRepository   persistence layer for groups
     * @param entityTransformer maps group entities to API responses
     */
    public GroupService(GroupRepository groupRepository, EntityTransformer entityTransformer) {
        this.groupRepository = groupRepository;
        this.entityTransformer = entityTransformer;
    }

    /**
     * Creates and persists a new expense group.
     *
     * @param request group name and optional description
     * @return the created group as an API response
     */
    @Transactional
    public GroupResponse createGroup(CreateGroupRequest request) {
        Group group = new Group();
        group.setName(request.getName());
        group.setDescription(request.getDescription());
        group.setDefaultCurrency(request.getDefaultCurrency() == null
                ? CurrencySupport.DEFAULT_CURRENCY
                : CurrencySupport.normalizeCurrencyCode(request.getDefaultCurrency()));
        return entityTransformer.toGroupResponse(groupRepository.save(group));
    }

    /**
     * Returns a single group by its identifier.
     *
     * @param groupId identifier of the group to retrieve
     * @return group details including member and expense counts
     * @throws ResourceNotFoundException if the group does not exist
     */
    @Transactional(readOnly = true)
    public GroupResponse getGroup(Long groupId) {
        return entityTransformer.toGroupResponse(findGroupOrThrow(groupId));
    }

    /**
     * Returns every expense group in the system.
     *
     * @return all groups mapped to API responses
     */
    @Transactional(readOnly = true)
    public List<GroupResponse> getAllGroups() {
        return groupRepository.findAll().stream()
                .map(entityTransformer::toGroupResponse)
                .toList();
    }

    /**
     * Loads a group entity or throws if it does not exist.
     * <p>
     * Intended for internal use by other services that need the raw entity
     * rather than a DTO.
     *
     * @param groupId identifier of the group to load
     * @return the persisted group entity
     * @throws ResourceNotFoundException if the group does not exist
     */
    Group findGroupOrThrow(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + groupId));
    }
}
