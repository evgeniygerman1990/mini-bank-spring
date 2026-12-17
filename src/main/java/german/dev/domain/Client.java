package german.dev.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "clients")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    @Setter
    private String fullName;

    @Column(name = "phone", nullable = false, length = 15)
    @Setter
    private String phone;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private Instant createdAt;

    @OneToMany(mappedBy = "client")
    private List<Account> accounts = new ArrayList<>();

    public Client(String fullName, String phone) {
        this.fullName = fullName;
        this.phone = phone;
    }

    public List<Account> getAccounts() {
        return Collections.unmodifiableList(accounts);
    }

    @Builder(builderMethodName = "fromDatabaseBuilder")
    public static Client fromDatabase(Long id, String fullName, String phone, Instant createdAt) {
        Client client = new Client(fullName, phone);
        client.id = id;
        client.createdAt = createdAt;
        return client;
    }
}