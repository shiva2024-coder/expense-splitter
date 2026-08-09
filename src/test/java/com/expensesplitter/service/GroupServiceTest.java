package com.expensesplitter.service;

import com.expensesplitter.dto.CreateGroupRequest;
import com.expensesplitter.dto.GroupResponse;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.model.Group;
import com.expensesplitter.transformer.EntityTransformer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock
    private com.expensesplitter.repository.GroupRepository groupRepository;

    @Mock
    private EntityTransformer entityTransformer;

    private ArgumentCaptor<Group> groupCaptor;

    private GroupService groupService;

    @BeforeEach
    void setUp() {
        groupService = new GroupService(groupRepository, entityTransformer);
        groupCaptor = ArgumentCaptor.forClass(Group.class);
    }

    @Test
    void createGroup_shouldSaveAndReturnResponse() {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("Trip");
        request.setDescription("Vacation");

        Group saved = new Group();
        saved.setId(1L);
        saved.setName("Trip");
        saved.setDescription("Vacation");

        GroupResponse response = new GroupResponse();
        response.setId(1L);
        response.setName("Trip");

        when(groupRepository.save(any(Group.class))).thenReturn(saved);
        when(entityTransformer.toGroupResponse(saved)).thenReturn(response);

        GroupResponse result = groupService.createGroup(request);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Trip");
        verify(groupRepository).save(groupCaptor.capture());
    }

    @Test
    void createGroup_withoutDefaultCurrency_shouldDefaultToInr() {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("Trip");

        Group saved = new Group();
        saved.setId(1L);
        saved.setName("Trip");
        saved.setDefaultCurrency("INR");

        when(groupRepository.save(any(Group.class))).thenReturn(saved);
        when(entityTransformer.toGroupResponse(saved)).thenReturn(new GroupResponse());

        groupService.createGroup(request);

        verify(groupRepository).save(groupCaptor.capture());
        assertThat(groupCaptor.getValue().getDefaultCurrency()).isEqualTo("INR");
    }

    @Test
    void createGroup_withDefaultCurrency_shouldNormalizeCode() {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("Trip");
        request.setDefaultCurrency("thb");

        Group saved = new Group();
        saved.setId(1L);
        saved.setDefaultCurrency("THB");

        when(groupRepository.save(any(Group.class))).thenReturn(saved);
        when(entityTransformer.toGroupResponse(saved)).thenReturn(new GroupResponse());

        groupService.createGroup(request);

        verify(groupRepository).save(groupCaptor.capture());
        assertThat(groupCaptor.getValue().getDefaultCurrency()).isEqualTo("THB");
    }

    @Test
    void createGroup_withInvalidDefaultCurrency_shouldThrow() {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("Trip");
        request.setDefaultCurrency("ZZZ");

        assertThatThrownBy(() -> groupService.createGroup(request))
                .isInstanceOf(com.expensesplitter.exception.BusinessValidationException.class)
                .hasMessageContaining("Invalid currency code");
    }

    @Test
    void getGroup_shouldReturnGroupWhenFound() {
        Group group = new Group();
        group.setId(1L);
        group.setName("Trip");

        GroupResponse response = new GroupResponse();
        response.setId(1L);
        response.setName("Trip");

        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(entityTransformer.toGroupResponse(group)).thenReturn(response);

        GroupResponse result = groupService.getGroup(1L);

        assertThat(result.getName()).isEqualTo("Trip");
    }

    @Test
    void getGroup_shouldThrowResourceNotFoundWhenMissing() {
        when(groupRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.getGroup(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Group not found");
    }

    @Test
    void getAllGroups_shouldMapAllToResponses() {
        Group group1 = new Group();
        group1.setId(1L);
        group1.setName("A");

        Group group2 = new Group();
        group2.setId(2L);
        group2.setName("B");

        GroupResponse response1 = new GroupResponse();
        response1.setId(1L);
        GroupResponse response2 = new GroupResponse();
        response2.setId(2L);

        when(groupRepository.findAll()).thenReturn(List.of(group1, group2));
        when(entityTransformer.toGroupResponse(group1)).thenReturn(response1);
        when(entityTransformer.toGroupResponse(group2)).thenReturn(response2);

        List<GroupResponse> results = groupService.getAllGroups();

        assertThat(results).hasSize(2);
    }

    @Test
    void getAllGroups_shouldReturnEmptyListWhenNoGroups() {
        when(groupRepository.findAll()).thenReturn(List.of());

        assertThat(groupService.getAllGroups()).isEmpty();
    }

    @Test
    void findGroupOrThrow_shouldReturnEntityWhenFound() {
        Group group = new Group();
        group.setId(1L);
        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));

        assertThat(groupService.findGroupOrThrow(1L)).isEqualTo(group);
    }

    @Test
    void findGroupOrThrow_shouldThrowWhenNotFound() {
        when(groupRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.findGroupOrThrow(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
