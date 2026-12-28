package donmani.donmani_server.fcm.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import donmani.donmani_server.fcm.entity.FCMToken;
import donmani.donmani_server.fcm.repository.FCMTokenRepository;
import donmani.donmani_server.user.entity.User;
import donmani.donmani_server.user.repository.UserRepository;
import jakarta.persistence.EntityManager;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(FCMService.class)
class FCMTokenTransferTest {
	@Autowired private FCMService fcmService;
	@Autowired private FCMTokenRepository tokens;
	@Autowired private UserRepository users;
	@Autowired private EntityManager entityManager;

	@Test
	void transfersTokenWhenBothUsersAlreadyHaveTokens() {
		User previous = users.save(User.builder().userKey("transfer-from").build());
		User current = users.save(User.builder().userKey("transfer-to").build());
		tokens.save(FCMToken.builder().user(previous).token("transfer-shared").build());
		FCMToken currentToken = tokens.save(FCMToken.builder().user(current).token("transfer-old").build());
		entityManager.flush();
		entityManager.clear();

		fcmService.saveOrUpdateToken("transfer-to", "transfer-shared");
		entityManager.flush();
		entityManager.clear();

		assertThat(tokens.findByUser(previous)).isEmpty();
		assertThat(tokens.findByToken("transfer-old")).isEmpty();
		FCMToken transferred = tokens.findByToken("transfer-shared").orElseThrow();
		assertThat(transferred.getId()).isEqualTo(currentToken.getId());
		assertThat(transferred.getUser().getId()).isEqualTo(current.getId());
	}
}
