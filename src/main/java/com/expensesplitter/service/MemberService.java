package com.expensesplitter.service;

import com.expensesplitter.dto.CreateMemberRequest;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.mapper.EntityMapper;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final GroupService groupService;
    private final EntityMapper entityMapper;

    public MemberService(MemberRepository memberRepository,
                         GroupService groupService,
                         EntityMapper entityMapper) {
        this.memberRepository = memberRepository;
        this.groupService = groupService;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public MemberResponse addMember(Long groupId, CreateMemberRequest request) {
        Group group = groupService.findGroupOrThrow(groupId);
        Member member = new Member();
        member.setName(request.getName());
        member.setGroup(group);
        return entityMapper.toMemberResponse(memberRepository.save(member));
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> getMembers(Long groupId) {
        groupService.findGroupOrThrow(groupId);
        return entityMapper.toMemberResponses(memberRepository.findByGroup_Id(groupId));
    }

    Member findMemberInGroupOrThrow(Long groupId, Long memberId) {
        return memberRepository.findByIdAndGroup_Id(memberId, groupId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member not found with id: " + memberId + " in group: " + groupId));
    }
}
