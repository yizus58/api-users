package com.nelumbo.webflux.infrastructure.adapter.out.persistence;

import com.nelumbo.webflux.domain.exception.UserHasMallCentersException;
import com.nelumbo.webflux.domain.model.MallCenter;
import com.nelumbo.webflux.domain.model.User;
import com.nelumbo.webflux.support.RequiresPostgres;
import com.nelumbo.webflux.support.TestPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs against a real PostgreSQL (see TestPostgres); the schema comes from schema.sql. */
@RequiresPostgres
@DataR2dbcTest
@Import({UserPersistenceAdapter.class, MallCenterPersistenceAdapter.class})
class PersistenceAdaptersTest {

    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry registry) {
        TestPostgres.registerProperties(registry);
    }

    @Autowired
    private UserPersistenceAdapter users;
    @Autowired
    private MallCenterPersistenceAdapter mallCenters;
    @Autowired
    private DatabaseClient databaseClient;

    @BeforeEach
    void cleanTables() {
        databaseClient.sql("DELETE FROM mall_centers").then()
                .then(databaseClient.sql("DELETE FROM users").then())
                .block();
    }

    @Test
    void insertAndFindUser_byIdEmailAndUsername() {
        User ana = User.newPartner("ana", "ana@mail.com", "hash");

        StepVerifier.create(users.insert(ana)).expectNext(ana).verifyComplete();
        StepVerifier.create(users.findById(ana.getId())).expectNext(ana).verifyComplete();
        StepVerifier.create(users.findByEmail("ana@mail.com")).expectNext(ana).verifyComplete();
        StepVerifier.create(users.findByUsername("ana")).expectNext(ana).verifyComplete();
        StepVerifier.create(users.findByEmail("nobody@mail.com")).verifyComplete();
        StepVerifier.create(users.findByUsername("nobody")).verifyComplete();
    }

    @Test
    void updateUser_changesTheExistingRow() {
        User ana = users.insert(User.newPartner("ana", "ana@mail.com", "hash")).block();
        User changed = ana.withProfile("ana2", "ana2@mail.com").withPasswordHash("hash2");

        StepVerifier.create(users.update(changed)).expectNext(changed).verifyComplete();
        StepVerifier.create(users.findAll()).expectNext(changed).verifyComplete();
    }

    @Test
    void insertUser_withDuplicateEmail_isRejectedByTheUniqueConstraint() {
        users.insert(User.newPartner("ana", "ana@mail.com", "hash")).block();

        StepVerifier.create(users.insert(User.newPartner("other", "ana@mail.com", "hash")))
                .expectError(DataIntegrityViolationException.class)
                .verify();
    }

    @Test
    void deleteUser_removesIt() {
        User ana = users.insert(User.newPartner("ana", "ana@mail.com", "hash")).block();

        StepVerifier.create(users.deleteById(ana.getId())).verifyComplete();
        StepVerifier.create(users.findById(ana.getId())).verifyComplete();
    }

    @Test
    void mallCenter_crudAndFindByUserId() {
        User owner = users.insert(User.newPartner("ana", "ana@mail.com", "hash")).block();
        MallCenter mall = MallCenter.create("Mall", "Calle 1", 10L, owner.getId());

        StepVerifier.create(mallCenters.insert(mall)).expectNext(mall).verifyComplete();
        StepVerifier.create(mallCenters.findByUserId(owner.getId())).expectNext(mall).verifyComplete();
        StepVerifier.create(mallCenters.findByUserId("other")).verifyComplete();

        MallCenter updated = mall.update("Mall 2", "Calle 2", 20L, owner.getId());
        StepVerifier.create(mallCenters.update(updated)).expectNext(updated).verifyComplete();
        StepVerifier.create(mallCenters.findById(mall.id())).expectNext(updated).verifyComplete();
        StepVerifier.create(mallCenters.findAll().collectList())
                .assertNext(all -> assertThat(all).containsExactly(updated))
                .verifyComplete();

        StepVerifier.create(mallCenters.deleteById(mall.id())).verifyComplete();
        StepVerifier.create(mallCenters.findById(mall.id())).verifyComplete();
    }

    @Test
    void deletingAUserThatOwnsMallCenters_isRejectedByTheForeignKey_asADomainConflict() {
        User owner = users.insert(User.newPartner("ana", "ana@mail.com", "hash")).block();
        mallCenters.insert(MallCenter.create("Mall", "Calle 1", 10L, owner.getId())).block();

        StepVerifier.create(users.deleteById(owner.getId()))
                .expectError(UserHasMallCentersException.class)
                .verify();
        StepVerifier.create(users.findById(owner.getId())).expectNextCount(1).verifyComplete();
    }
}
