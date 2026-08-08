package com.expensesplitter.service;

import com.expensesplitter.dto.CreateMemberRequest;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.transformer.EntityTransformer;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service for managing members within expense groups.
 * <p>
 * Members represent the people who pay for and share expenses. Each member
 * belongs to exactly one group and is referenced when recording expenses
 * and calculating balances.
 */
@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final GroupService groupService;
    private final EntityTransformer entityTransformer;

    /**
     * Creates the service with required dependencies.
     *
     * @param memberRepository  persistence layer for members
     * @param groupService      used to validate group existence
     * @param entityTransformer maps member entities to API responses
     */
    public MemberService(MemberRepository memberRepository,
                         GroupService groupService,
                         EntityTransformer entityTransformer) {
        this.memberRepository = memberRepository;
        this.groupService = groupService;
        this.entityTransformer = entityTransformer;
    }

    /**
     * Adds a new member to the given group.
     *
     * @param groupId identifier of the group the member belongs to
     * @param request member display name
     * @return the created member as an API response
     * @throws ResourceNotFoundException if the group does not exist
     */
    @Transactional
    public MemberResponse addMember(Long groupId, CreateMemberRequest request) {
        Group group = groupService.findGroupOrThrow(groupId);
        Member member = new Member();
        member.setName(request.getName());
        member.setGroup(group);
        return entityTransformer.toMemberResponse(memberRepository.save(member));
    }

    /**
     * Lists all members in the given group.
     *
     * @param groupId identifier of the group whose members should be returned
     * @return members belonging to the group
     * @throws ResourceNotFoundException if the group does not exist
     */
    @Transactional(readOnly = true)
    public List<MemberResponse> getMembers(Long groupId) {
        groupService.findGroupOrThrow(groupId);
        return entityTransformer.toMemberResponses(memberRepository.findByGroup_Id(groupId));
    }

    /**
     * Loads a member scoped to a group or throws if not found.
     * <p>
     * Ensures the member belongs to the specified group, preventing cross-group
     * references when recording expenses or splits.
     *
     * @param groupId  identifier of the group the member must belong to
     * @param memberId identifier of the member to load
     * @return the persisted member entity
     * @throws ResourceNotFoundException if the member does not exist in the group
     */
    Member findMemberInGroupOrThrow(Long groupId, Long memberId) {
        return memberRepository.findByIdAndGroup_Id(memberId, groupId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member not found with id: " + memberId + " in group: " + groupId));
    }
}
