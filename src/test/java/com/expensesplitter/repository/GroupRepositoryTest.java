package com.expensesplitter.repository;

import com.expensesplitter.model.Group;
import com.expensesplitter.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GroupRepositoryTest extends AbstractRepositoryTest {

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void save_shouldPersistGroupWithGeneratedId() {
        Group saved = groupRepository.save(TestDataFactory.group("Trip", "Vacation"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Trip");
        assertThat(saved.getDescription()).isEqualTo("Vacation");
    }

    @Test
    void findById_shouldReturnGroupWhenExists() {
        Group saved = entityManager.persist(TestDataFactory.group("Trip"));

        assertThat(groupRepository.findById(saved.getId())).isPresent();
    }

    @Test
    void findById_shouldReturnEmptyWhenNotFound() {
        assertThat(groupRepository.findById(9999L)).isEmpty();
    }

    @Test
    void findAll_shouldReturnAllGroups() {
        entityManager.persist(TestDataFactory.group("A"));
        entityManager.persist(TestDataFactory.group("B"));

        List<Group> groups = groupRepository.findAll();

        assertThat(groups).hasSizeGreaterThanOrEqualTo(2);
    }
}
