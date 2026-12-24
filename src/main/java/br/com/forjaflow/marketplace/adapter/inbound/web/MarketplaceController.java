package br.com.forjaflow.marketplace.adapter.inbound.web;

import br.com.forjaflow.marketplace.domain.MarketplaceOrderSource;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;
import br.com.forjaflow.marketplace.application.MarketplaceUseCase;
import br.com.forjaflow.marketplace.application.dto.ChannelView;
import br.com.forjaflow.marketplace.application.dto.OrderLine;
import br.com.forjaflow.marketplace.application.dto.OrderView;
import br.com.forjaflow.marketplace.application.dto.WebhookView;
import br.com.forjaflow.marketplace.adapter.inbound.web.dto.ChannelRequest;
import br.com.forjaflow.marketplace.adapter.inbound.web.dto.OrderLineRequest;
import br.com.forjaflow.marketplace.adapter.inbound.web.dto.OrderRequest;
import br.com.forjaflow.marketplace.adapter.inbound.web.dto.StatusRequest;
import br.com.forjaflow.marketplace.adapter.inbound.web.dto.WebhookRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MarketplaceController {
    private final MarketplaceUseCase marketplace;

    @PostMapping("/channels")
    @ResponseStatus(HttpStatus.CREATED)
    public ChannelView createChannel(@Valid @RequestBody ChannelRequest request) {
        return marketplace.createChannel(request.name(), request.displayName(), request.commissionPercent(),
                request.fixedFee(), request.freeShippingPercent());
    }

    @GetMapping("/channels")
    public List<ChannelView> listChannels() {
        return marketplace.listChannels();
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderView createOrder(@Valid @RequestBody OrderRequest request) {
        List<OrderLine> lines = request.items().stream()
                .map(item -> new OrderLine(item.variationId(), item.quantity(), item.unitPrice(), item.plannedPrintMinutes()))
                .toList();
        return marketplace.createOrder(request.channelId(), request.externalOrderId(), request.source(),
                request.customerName(), request.customerPhone(), request.customerReference(),
                request.shippingDeadline(), request.notes(),
                request.marketplaceFee(), request.shippingFee(), lines);
    }

    @GetMapping("/orders")
    public List<OrderView> listOrders(@RequestParam(required = false) MarketplaceOrderStatus status) {
        return marketplace.listOrders(status);
    }

    @PutMapping("/orders/{id}/status")
    public OrderView setOrderStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return marketplace.changeOrderStatus(id, request.status());
    }

    @PutMapping("/orders/{id}")
    public OrderView updateOrder(@PathVariable UUID id, @Valid @RequestBody OrderRequest request) {
        List<OrderLine> lines = request.items().stream()
                .map(item -> new OrderLine(item.variationId(), item.quantity(), item.unitPrice(), item.plannedPrintMinutes()))
                .toList();
        return marketplace.updateOrder(id, request.channelId(), request.externalOrderId(), request.source(),
                request.customerName(), request.customerPhone(), request.customerReference(),
                request.shippingDeadline(), request.notes(),
                request.marketplaceFee(), request.shippingFee(), lines);
    }

    @PostMapping("/channels/{channelId}/webhooks")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public WebhookView receiveWebhook(@PathVariable UUID channelId, @Valid @RequestBody WebhookRequest request) {
        return marketplace.receiveWebhook(channelId, request.externalEventId(), request.eventType(), request.payload());
    }

    @PostMapping("/channels/{channelId}/webhooks/{eventId}/retry")
    public WebhookView retryWebhook(@PathVariable UUID channelId, @PathVariable UUID eventId) {
        return marketplace.retryWebhook(channelId, eventId);
    }

}
