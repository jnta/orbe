package dev.jnta.orbe.capture.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

@Schema(
    description = "Edição dos campos de um item da captura (valores inválidos são sinalizados).")
public record EditarItemCapturaRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description =
                "Título do item; pode estar vazio ou longo no rascunho (status inválido), mas deve"
                    + " existir como string.",
            example = "Ligar para o dentista")
        @NotNull(message = "Informe o título do item.")
        @Size(max = 2000, message = "O título enviado é longo demais.")
        String titulo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Tipo do item: tarefa ou estudo.",
            allowableValues = {"tarefa", "estudo"},
            example = "tarefa")
        @NotBlank(message = "Informe o tipo do item.")
        @Pattern(regexp = "tarefa|estudo", message = "O tipo deve ser tarefa ou estudo.")
        String tipo,
    @Schema(
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            nullable = true,
            description = "Duração estimada em minutos (estudo); inteiro entre 1 e 1440.",
            example = "40")
        @Nullable Integer estimativaMinutos,
    @Schema(
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            nullable = true,
            description = "Referência externa http(s) opcional (estudo).",
            example = "https://exemplo.org/material")
        @Size(max = 2000, message = "A referência enviada é longa demais.")
        @Nullable String referenciaUrl) {}
