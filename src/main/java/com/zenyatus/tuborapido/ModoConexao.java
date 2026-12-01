package com.zenyatus.tuborapido;

public enum ModoConexao {
    NENHUM,  // Não conectado
    TUBO,    // Conectado a outro tubo (neutro)
    ENTRADA, // Conectado a um inventário, puxando itens (vermelho)
    SAIDA,   // Conectado a um inventário, empurrando itens (verde)
    ENTRADA_SAIDA, // v31: MODO REMOVIDO do bocal (pedido do dono do mod) — bocal
                   // só tem ENTRADA (vermelho) ou SAIDA (verde). O valor continua
                   // aqui SÓ pra não quebrar mundos salvos (o NBT grava o ordinal
                   // do enum): na leitura vira ENTRADA e nenhum ciclo seleciona
                   // esse modo de novo.
    // ===== v8: MODO OVERALL (acesso por item especial) =====
    // IMPORTANTE: os novos valores ficam SEMPRE no fim (depois dos antigos)
    // para não quebrar mundos salvos (o NBT grava o ordinal do enum).
    ENTRADA_OVERALL,
    SAIDA_OVERALL,
    // v31: idem ENTRADA_SAIDA — modo puxa-e-empurra removido; valor mantido
    // só pelo ordinal (mundos salvos não quebram). Na leitura vira
    // ENTRADA_OVERALL e nenhum ciclo o seleciona de novo.
    ENTRADA_SAIDA_OVERALL,
    ENTRADA_OVER;

    public boolean isBocal() {
        return this != NENHUM && this != TUBO;
    }

    public boolean isOverall() {
        return this == ENTRADA_OVERALL || this == SAIDA_OVERALL || this == ENTRADA_SAIDA_OVERALL;
    }

    /** Modos que PUXAM do inventário/máquina (entrada de itens/fluido/energia no tubo). */
    public boolean puxa() {
        return this == ENTRADA || this == ENTRADA_SAIDA || this == ENTRADA_OVERALL || this == ENTRADA_SAIDA_OVERALL;
    }

    /** Modos que EMPURRAM para o inventário/máquina (saída de itens/fluido/energia do tubo). */
    public boolean empurra() {
        return this == SAIDA || this == ENTRADA_SAIDA || this == SAIDA_OVERALL || this == ENTRADA_SAIDA_OVERALL;
    }
    /**
     * v31: ciclo normal do bocal — só ENTRADA (vermelho) e SAIDA (verde).
     * O modo ENTRADA/SAIDA (puxa e empurra ao mesmo tempo, roxo/azul) foi
     * removido por pedido do dono do mod. Bocal de mundo antigo que ainda
     * chega aqui em ENTRADA_SAIDA (antes da leitura do NBT converter)
     * escapa pra SAIDA.
     */
    public ModoConexao proximoNormal() {
        switch (this) {
            case SAIDA:         return ENTRADA;
            case ENTRADA:       return SAIDA;   // v31: pulou o ENTRADA/SAIDA
            case ENTRADA_SAIDA: return SAIDA;   // v31: legado escapa
            case ENTRADA_OVER:  return ENTRADA;
            default:            return this;
        }
    }

    /** v31: ciclo overall sem o modo puxa-e-empurra (legado escapa). */
    public ModoConexao proximoOverall() {
        switch (this) {
            case ENTRADA_OVERALL:       return SAIDA_OVERALL;   // v31: pulou o E/S + REDE
            case SAIDA_OVERALL:         return ENTRADA_OVERALL; // v31: ida e volta direto
            case ENTRADA_SAIDA_OVERALL: return ENTRADA_OVERALL; // v31: legado escapa
            case ENTRADA_OVER:          return ENTRADA_OVERALL;
            default:                    return this;
        }
    }

    public ModoConexao equivalenteNormal() {
        switch (this) {
            case ENTRADA_OVERALL:       return ENTRADA;
            case SAIDA_OVERALL:         return SAIDA;
            case ENTRADA_SAIDA_OVERALL: return ENTRADA; // v31: modo removido vira ENTRADA
            case ENTRADA_OVER:          return ENTRADA;
            default:                    return this;
        }
    }

    public ModoConexao equivalenteOverall() {
        switch (this) {
            case ENTRADA:       return ENTRADA_OVERALL;
            case SAIDA:         return SAIDA_OVERALL;
            case ENTRADA_SAIDA: return ENTRADA_OVERALL; // v31: nunca recria o modo removido
            case ENTRADA_OVER:  return ENTRADA_OVERALL;
            default:            return this;
        }
    }

    /**
     * v19: ciclo da OMNI TOOL no bocal:
     * ENTRADA -> SAIDA -> NENHUM (bocal some) -> ENTRADA...
     * (v31: sem o modo ENTRADA/SAIDA — foi removido; bocal de mundo antigo
     * que ainda estiver nele escapa na hora.)
     * (e o equivalente na familia OVERALL). Para o bocal voltar depois de
     * NENHUM: quebra o tubo e coloca de novo, ou usa a Omni Tool no CENTRO
     * do tubo (restaura as conexões automáticas).
     */
    public ModoConexao proximoComFerramenta() {
        switch (this) {
            case ENTRADA:               return SAIDA;          // v31: pulou o ENTRADA/SAIDA
            case ENTRADA_SAIDA:         return SAIDA;          // v31: legado escapa
            case SAIDA:                 return NENHUM;
            case NENHUM:                return ENTRADA;
            case ENTRADA_OVERALL:       return SAIDA_OVERALL;  // v31: pulou o E/S + REDE
            case ENTRADA_SAIDA_OVERALL: return SAIDA_OVERALL;  // v31: legado escapa
            case ENTRADA_OVER:          return NENHUM;
            case SAIDA_OVERALL:         return NENHUM;
            default:                    return this; // TUBO é tratado antes (desgrudar)
        }
    }

    /** Nome do modo pro chat (bilingue v23: segue o idioma do jogo). */
    public String nomeBonito() {
        switch (this) {
            case NENHUM:               return Lingua.t("NENHUM", "NONE");
            case TUBO:                 return Lingua.t("JUNCAO", "JUNCTION");
            case ENTRADA:              return Lingua.t("ENTRADA", "INPUT");
            case SAIDA:                return Lingua.t("SAIDA", "OUTPUT");
            case ENTRADA_SAIDA:        return Lingua.t("ENTRADA/SAIDA", "IN/OUT");
            case ENTRADA_OVERALL:      return Lingua.t("ENTRADA + REDE", "INPUT + NET");
            case SAIDA_OVERALL:        return Lingua.t("SAIDA + REDE", "OUTPUT + NET");
            case ENTRADA_SAIDA_OVERALL:return Lingua.t("E/S + REDE", "I/O + NET");
            case ENTRADA_OVER:         return Lingua.t("ENTRADA + REDE + OVER", "INPUT + NET + OVER");
            default:                   return name();
        }
    }
}
