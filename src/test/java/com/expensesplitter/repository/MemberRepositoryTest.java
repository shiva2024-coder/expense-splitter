package com.expensesplitter.repository;

import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.support.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MemberRepositoryTest extends AbstractRepositoryTest {

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Group groupA;
    private Group groupB;
    private Member memberInA;

    @BeforeEach
    void setUp() {
        groupA = entityManager.persist(TestDataFactory.group("Group A"));
        groupB = entityManager.persist(TestDataFactory.group("Group B"));
        memberInA = entityManager.persist(TestDataFactory.member(groupA, "Alice"));
        entityManager.persist(TestDataFactory.member(groupA, "Bob"));
        entityManager.persist(TestDataFactory.member(groupB, "Charlie"));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void save_shouldPersistMemberLinkedToGroup() {
        Group group = entityManager.find(Group.class, groupA.getId());
        Member saved = memberRepository.save(TestDataFactory.member(group, "Diana"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getGroup().getId()).isEqualTo(group.getId());
    }

    @Test
    void findByGroup_Id_shouldReturnOnlyMembersInGroup() {
        List<Member> members = memberRepository.findByGroup_Id(groupA.getId());

        assertThat(members).hasSize(2);
        assertThat(members).extracting(Member::getName).containsExactlyInAnyOrder("Alice", "Bob");
    }

    @Test
    void findByGroup_Id_shouldReturnEmptyForGroupWithNoMembers() {
        Group emptyGroup = entityManager.persist(TestDataFactory.group("Empty"));
        entityManager.flush();

        assertThat(memberRepository.findByGroup_Id(emptyGroup.getId())).isEmpty();
    }

    @Test
    void findByIdAndGroup_Id_shouldReturnMemberWhenInGroup() {
        assertThat(memberRepository.findByIdAndGroup_Id(memberInA.getId(), groupA.getId())).isPresent();
    }

    @Test
    void findByIdAndGroup_Id_shouldReturnEmptyWhenMemberInDifferentGroup() {
        assertThat(memberRepository.findByIdAndGroup_Id(memberInA.getId(), groupB.getId())).isEmpty();
    }

    @Test
    void findByIdAndGroup_Id_shouldReturnEmptyWhenMemberNotFound() {
        assertThat(memberRepository.findByIdAndGroup_Id(9999L, groupA.getId())).isEmpty();
    }
}
