package german.dev.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientTest {

    @Test
    void shouldCreateClient() {
        Client client = new Client("Test Client", "999999");

        assertNull(client.getId());
        assertEquals("Test Client", client.getFullName());
        assertEquals("999999", client.getPhone());
        assertNull(client.getCreatedAt());
        assertTrue(client.getAccounts().isEmpty());
    }

    @Test
    void shouldProtectAccountsFromModification() {
        Client client = new Client("Test Client", "999999");
        Account account = new Account("001", Currency.RUB, client);

        assertThrows(UnsupportedOperationException.class, () ->
                client.getAccounts().add(account));

        assertTrue(client.getAccounts().isEmpty());
    }

    @Test
    void shouldRestoreClientFromDatabase() {
        Instant createdAt = Instant.parse("2025-01-01T10:00:00Z");

        Client client = Client.fromDatabaseBuilder()
                .id(1L)
                .fullName("Test Client")
                .phone("999999")
                .createdAt(createdAt)
                .build();

        assertEquals(1L, client.getId());
        assertEquals("Test Client", client.getFullName());
        assertEquals("999999", client.getPhone());
        assertEquals(createdAt, client.getCreatedAt());
    }
}