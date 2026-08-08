package com.expensesplitter.repository;

import com.expensesplitter.model.Group;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence layer for {@link Group} entities.
 * <p>
 * Provides standard JPA CRUD operations for expense groups. Custom query
 * methods are not required because group lookups use primary-key access.
 */
public interface GroupRepository extends JpaRepository<Group, Long> {
}
