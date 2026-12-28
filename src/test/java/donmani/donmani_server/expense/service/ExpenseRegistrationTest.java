package donmani.donmani_server.expense.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;

import donmani.donmani_server.common.exception.ApiErrorCode;
import donmani.donmani_server.common.exception.ApiException;
import donmani.donmani_server.expense.controller.ExpenseController;
import donmani.donmani_server.expense.dto.ExpenseRequestDTO;
import donmani.donmani_server.expense.dto.RecordDTO;
import donmani.donmani_server.expense.repository.ExpenseRepository;
import donmani.donmani_server.feedback.service.FeedbackService;
import donmani.donmani_server.reward.service.RewardService;
import donmani.donmani_server.user.entity.User;
import donmani.donmani_server.user.repository.UserRepository;
import donmani.donmani_server.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class ExpenseRegistrationTest {
	@Mock private UserRepository users;
	@Mock private ExpenseRepository expenses;
	@Mock private FeedbackService feedback;
	@Mock private RewardService rewards;
	@Mock private UserService userService;
	@InjectMocks private ExpenseService service;

	private final LocalDate date = LocalDate.of(2026, 12, 10);
	private final ExpenseRequestDTO request = ExpenseRequestDTO.builder().userKey("user-key")
		.records(List.of(RecordDTO.builder().date(date).build())).build();

	@Test
	void locksUserBeforeWritingNoSpendRecordFeedbackAndReward() {
		User user = User.builder().id(1L).userKey("user-key").build();
		when(users.findByIdentifierForUpdate("user-key")).thenReturn(Optional.of(user));

		new ExpenseController(service).addExpenseV1(request);

		var order = inOrder(users, expenses, feedback, rewards);
		order.verify(users).findByIdentifierForUpdate("user-key");
		order.verify(expenses).saveAll(anyList());
		order.verify(feedback).addFeedback(user, date);
		order.verify(feedback).openFeedback(user);
		order.verify(rewards).acquireRandomItems(user);
	}

	@Test
	void missingUserKeepsOriginalApiError() {
		when(users.findByIdentifierForUpdate("user-key")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> new ExpenseController(service).addExpenseV1(request))
			.isInstanceOfSatisfying(ApiException.class,
				ex -> assertThat(ex.getErrorCode()).isEqualTo(ApiErrorCode.USER_NOT_FOUND));
		verifyNoInteractions(expenses, feedback, rewards);
	}

	@Test
	void lockFailureReachesExceptionHandlerWithItsOriginalCause() {
		var deadlock = new CannotAcquireLockException("deadlock");
		when(users.findByIdentifierForUpdate("user-key")).thenThrow(deadlock);
		assertThatThrownBy(() -> new ExpenseController(service).addExpenseV1(request))
			.isInstanceOfSatisfying(ApiException.class, ex -> {
				assertThat(ex.getErrorCode()).isEqualTo(ApiErrorCode.EXPENSE_LOCK_FAILED);
				assertThat(ex.getCause()).isSameAs(deadlock);
			});
		verifyNoInteractions(expenses, feedback, rewards);
	}
}
