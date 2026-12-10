package br.com.forjaflow.marketplace.adapter.inbound.web;

import br.com.forjaflow.marketplace.application.MarketplaceUseCase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MarketplaceControllerTest {
    private final MarketplaceUseCase marketplace = mock(MarketplaceUseCase.class);
    private final MarketplaceController controller = new MarketplaceController(marketplace);

    @Test
    void listsChannels() {
        when(marketplace.listChannels()).thenReturn(List.of());

        controller.listChannels();

        verify(marketplace).listChannels();
    }
}
