package com.expensesplitter.repository;

import com.expensesplitter.model.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Persistence layer for {@link Member} entities.
 * <p>
 * Provides CRUD operations and group-scoped lookups to ensure members are
 * accessed only within their owning group.
 */
public interface MemberRepository extends JpaRepository<Member, Long> {

    /**
     * Returns all members belonging to the given group.
     *
     * @param groupId identifier of the group whose members should be returned
     * @return members in the specified group
     */
    List<Member> findByGroup_Id(Long groupId);

    /**
     * Finds a member by id only if it belongs to the specified group.
     *
     * @param id      identifier of the member to retrieve
     * @param groupId identifier of the group the member must belong to
     * @return the member if found within the group
     */
    Optional<Member> findByIdAndGroup_Id(Long id, Long groupId);
}
