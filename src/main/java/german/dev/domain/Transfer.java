package german.dev.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

import static german.dev.validation.MoneyLimits.UPPER_BOUND_EXCLUSIVE_VALUE;


@Entity
@Table(name = "transfers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Transfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_account_id", nullable = false)
    @NotNull
    private Account fromAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_account_id", nullable = false)
    @NotNull
    private Account toAccount;

    @Column(nullable = false, precision = 19, scale = 2)
    @NotNull
    @Positive
    @DecimalMax(value = UPPER_BOUND_EXCLUSIVE_VALUE, inclusive = false, message = "Сумма перевода превышает максимально допустимое значение")
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @NotNull
    private TransferStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    private String comment;

    public Transfer(Account fromAccount, Account toAccount, BigDecimal amount, String comment) {
        if (fromAccount == null || toAccount == null || amount == null) {
            throw new IllegalArgumentException("Счета и сумма перевода не должны быть null");
        }
        if (fromAccount == toAccount ||
                fromAccount.getId() != null && toAccount.getId() != null &&
                        fromAccount.getId().equals(toAccount.getId())) {
            throw new IllegalArgumentException("Счета должны быть разные");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Сумма перевода должна быть больше 0");
        }
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.amount = amount;
        this.status = TransferStatus.CREATED;
        this.comment = comment;
    }

    public void markSuccess() {
        if (status == TransferStatus.FAILED) {
            throw new IllegalStateException("Статус FAILED изменить нельзя");
        }
        if (status == TransferStatus.CREATED) {
            this.status = TransferStatus.SUCCESS;
        }
    }

    public void markFailed() {
        if (status == TransferStatus.SUCCESS) {
            throw new IllegalStateException("Статус SUCCESS изменить нельзя");
        }
        if (status == TransferStatus.CREATED) {
            this.status = TransferStatus.FAILED;
        }
    }

    public void assignGeneratedId(Long generatedId) {
        if (generatedId == null || generatedId <= 0) {
            throw new IllegalArgumentException("Некорректный ID перевода");
        }
        if (this.id != null) {
            throw new IllegalStateException("ID уже существует");
        }
        this.id = generatedId;
    }

    public void assignCreatedAt(Instant createdAt) {
        if (createdAt == null) {
            throw new IllegalArgumentException("Дата не может быть NULL");
        }
        if (this.createdAt != null) {
            throw new IllegalStateException("Дата создания перевода уже установлена");
        }
        this.createdAt = createdAt;
    }

    @Builder(builderMethodName = "fromDatabaseBuilder")
    public static Transfer fromDatabase(
            Long id,
            Account fromAccount,
            Account toAccount,
            BigDecimal amount,
            TransferStatus status,
            String comment,
            Instant createdAt
    ) {
        Transfer newTransfer = new Transfer(fromAccount, toAccount, amount, comment);
        newTransfer.id = id;
        newTransfer.status = status;
        newTransfer.createdAt = createdAt;
        return newTransfer;
    }

    @AssertTrue(message = "Сумма перевода должна иметь не более двух знаков после запятой")
    public boolean isAmountScaleValid() {
         return amount == null || getAmount().stripTrailingZeros().scale() <= 2;
    }

    @AssertTrue(message = "Счета отправителя и получателя должны быть разными")
    public boolean isAccountsDifferent() {
        return getFromAccount() == null || getToAccount() == null ||
                getFromAccount().getId() == null || getToAccount().getId() == null ||
                !getFromAccount().getId().equals(getToAccount().getId());
    }
}
