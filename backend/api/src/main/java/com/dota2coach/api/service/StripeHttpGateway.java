package com.dota2coach.api.service;

import com.dota2coach.api.config.StripeProperties;
import com.dota2coach.api.service.CobrancaException.Reason;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Chamadas à API REST da Stripe, com a chave secreta do .env. */
public class StripeHttpGateway implements StripeGateway {

    private final RestClient http;

    public StripeHttpGateway(RestClient.Builder builder, StripeProperties properties) {
        this.http = builder.baseUrl(properties.apiUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.secretKey())
                .build();
    }

    @Override
    public String criarCheckout(String precoId, long accountId, String clienteId, String sucessoUrl,
            String cancelarUrl, String origem) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("mode", "subscription");
        form.add("line_items[0][price]", precoId);
        form.add("line_items[0][quantity]", "1");
        form.add("success_url", sucessoUrl);
        form.add("cancel_url", cancelarUrl);
        form.add("client_reference_id", String.valueOf(accountId));
        form.add("metadata[account_id]", String.valueOf(accountId));
        form.add("subscription_data[metadata][account_id]", String.valueOf(accountId));
        form.add("locale", "pt-BR");
        form.add("allow_promotion_codes", "true");
        if (clienteId != null) {
            form.add("customer", clienteId);
        }
        if (origem != null) {
            form.add("subscription_data[metadata][origem]", origem);
        }
        return post("/v1/checkout/sessions", form).path("url").asText();
    }

    @Override
    public String criarPortal(String clienteId, String voltarUrl) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("customer", clienteId);
        form.add("return_url", voltarUrl);
        return post("/v1/billing_portal/sessions", form).path("url").asText();
    }

    @Override
    public JsonNode buscarAssinatura(String assinaturaId) {
        try {
            return http.get().uri("/v1/subscriptions/{id}", assinaturaId).retrieve().body(JsonNode.class);
        } catch (RestClientException e) {
            throw falha(e);
        }
    }

    @Override
    public void cancelarAgora(String assinaturaId) {
        try {
            http.delete().uri("/v1/subscriptions/{id}", assinaturaId).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw falha(e);
        }
    }

    @Override
    public boolean reembolsarUltimoPagamento(String clienteId) {
        JsonNode cobrancas;
        try {
            cobrancas = http.get().uri("/v1/charges?customer={c}&limit=1", clienteId).retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw falha(e);
        }
        JsonNode ultima = cobrancas == null ? null : cobrancas.path("data").path(0);
        if (ultima == null || ultima.isMissingNode() || !ultima.path("paid").asBoolean(false)
                || ultima.path("refunded").asBoolean(false)) {
            return false;
        }
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("charge", ultima.path("id").asText());
        form.add("reason", "requested_by_customer");
        post("/v1/refunds", form);
        return true;
    }

    private JsonNode post(String path, MultiValueMap<String, String> form) {
        try {
            return http.post().uri(path).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw falha(e);
        }
    }

    private static CobrancaException falha(RestClientException e) {
        return new CobrancaException(Reason.PROVIDER_ERROR,
                "O sistema de pagamento não respondeu agora. Tente de novo em alguns minutos.", e);
    }
}
