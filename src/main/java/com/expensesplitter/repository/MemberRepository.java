package com.expensesplitter.repository;

import com.expensesplitter.model.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    List<Member> findByGroup_Id(Long groupId);

    Optional<Member> findByIdAndGroup_Id(Long id, Long groupId);
}
