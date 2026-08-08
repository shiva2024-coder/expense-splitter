package com.expensesplitter.service;

import com.expensesplitter.dto.CreateMemberRequest;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.repository.MemberRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private GroupService groupService;

    @Mock
    private EntityTransformer entityTransformer;

    private MemberService memberService;

    private Group group;

    @BeforeEach
    void setUp() {
        memberService = new MemberService(memberRepository, groupService, entityTransformer);
        group = new Group();
        group.setId(1L);
        group.setName("Trip");
    }

    @Test
    void addMember_shouldSaveMemberLinkedToGroup() {
        CreateMemberRequest request = new CreateMemberRequest();
        request.setName("Alice");

        Member saved = new Member();
        saved.setId(10L);
        saved.setName("Alice");
        saved.setGroup(group);

        MemberResponse response = new MemberResponse(10L, "Alice");

        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberRepository.save(any(Member.class))).thenReturn(saved);
        when(entityTransformer.toMemberResponse(saved)).thenReturn(response);

        MemberResponse result = memberService.addMember(1L, request);

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getName()).isEqualTo("Alice");
    }

    @Test
    void addMember_shouldThrowWhenGroupNotFound() {
        when(groupService.findGroupOrThrow(1L))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        CreateMemberRequest request = new CreateMemberRequest();
        request.setName("Alice");

        assertThatThrownBy(() -> memberService.addMember(1L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getMembers_shouldReturnMembersForGroup() {
        Member alice = new Member();
        alice.setId(1L);
        alice.setName("Alice");

        Member bob = new Member();
        bob.setId(2L);
        bob.setName("Bob");

        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberRepository.findByGroup_Id(1L)).thenReturn(List.of(alice, bob));
        when(entityTransformer.toMemberResponses(List.of(alice, bob)))
                .thenReturn(List.of(new MemberResponse(1L, "Alice"), new MemberResponse(2L, "Bob")));

        List<MemberResponse> members = memberService.getMembers(1L);

        assertThat(members).hasSize(2);
    }

    @Test
    void getMembers_shouldThrowWhenGroupNotFound() {
        when(groupService.findGroupOrThrow(1L))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        assertThatThrownBy(() -> memberService.getMembers(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getMembers_shouldReturnEmptyListWhenNoMembers() {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberRepository.findByGroup_Id(1L)).thenReturn(List.of());
        when(entityTransformer.toMemberResponses(List.of())).thenReturn(List.of());

        assertThat(memberService.getMembers(1L)).isEmpty();
    }

    @Test
    void findMemberInGroupOrThrow_shouldReturnMemberWhenFound() {
        Member member = new Member();
        member.setId(5L);
        member.setName("Alice");

        when(memberRepository.findByIdAndGroup_Id(5L, 1L)).thenReturn(Optional.of(member));

        assertThat(memberService.findMemberInGroupOrThrow(1L, 5L)).isEqualTo(member);
    }

    @Test
    void findMemberInGroupOrThrow_shouldThrowWhenNotInGroup() {
        when(memberRepository.findByIdAndGroup_Id(5L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> memberService.findMemberInGroupOrThrow(1L, 5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Member not found");
    }
}
