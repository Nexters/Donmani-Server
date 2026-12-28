package donmani.donmani_server.user.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import donmani.donmani_server.fcm.entity.FCMToken;
import donmani.donmani_server.user.entity.User;
import jakarta.persistence.EntityManager;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryLockTest {
	@Autowired private UserRepository users;
	@Autowired private EntityManager entityManager;

	@Test
	void findsTheSameUserForUpdateByDeviceKeyAndByToken() {
		User user = users.save(User.builder().userKey("lock-user").build());
		entityManager.persist(FCMToken.builder().user(user).token("lock-token").build());
		entityManager.flush();
		entityManager.clear();

		assertThat(users.findByIdentifierForUpdate("lock-user")).map(User::getId).contains(user.getId());
		assertThat(users.findByIdentifierForUpdate("lock-token")).map(User::getId).contains(user.getId());
		assertThat(users.findByIdentifierForUpdate("missing-identifier")).isEmpty();
	}
}
