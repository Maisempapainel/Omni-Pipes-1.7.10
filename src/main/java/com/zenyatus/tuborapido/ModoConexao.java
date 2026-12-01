package com.zenyatus.tuborapido;

public enum ModoConexao {
    NENHUM,
    TUBO,
    ENTRADA,
    SAIDA,
    ENTRADA_SAIDA,
    // ===== v8: modo OVERALL (rede de maquinas conectadas) =====
    ENTRADA_OVERALL,
    SAIDA_OVERALL,
    ENTRADA_SAIDA_OVERALL,
    // Ordinal legado mantido apenas para compatibilidade de mundos antigos (convertido para ENTRADA no carregamento)
    ENTRADA_OVER;

    public boolean isBocal() {
        return this != NENHUM && this != TUBO && this != ENTRADA_OVER;
    }

    public boolean isOverall() {
        return this == ENTRADA_OVERALL || this == SAIDA_OVERALL || this == ENTRADA_SAIDA_OVERALL;
    }

    public boolean puxa() {
        return this == ENTRADA || this == ENTRADA_SAIDA
            || this == ENTRADA_OVERALL || this == ENTRADA_SAIDA_OVERALL;
    }

    public boolean empurra() {
        return this == SAIDA || this == ENTRADA_SAIDA
            || this == SAIDA_OVERALL || this == ENTRADA_SAIDA_OVERALL;
    }

    public ModoConexao proximoNormal() {
        if (this == ENTRADA) return SAIDA;
        return ENTRADA;
    }

    public ModoConexao proximoOverall() {
        if (this == ENTRADA_OVERALL) return SAIDA_OVERALL;
        return ENTRADA_OVERALL;
    }

    public ModoConexao equivalenteOverall() {
        switch (this) {
            case ENTRADA:
            case ENTRADA_OVER:  return ENTRADA_OVERALL;
            case SAIDA:         return SAIDA_OVERALL;
            case ENTRADA_SAIDA: return ENTRADA_OVERALL;
            default:            return this;
        }
    }

    public ModoConexao equivalenteNormal() {
        switch (this) {
            case ENTRADA_OVERALL:       return ENTRADA;
            case ENTRADA_OVER:          return ENTRADA;
            case SAIDA_OVERALL:         return SAIDA;
            case ENTRADA_SAIDA_OVERALL: return ENTRADA;
            default:                    return this;
        }
    }

    public ModoConexao proximoComFerramenta() {
        switch (this) {
            case ENTRADA:               return SAIDA;
            case ENTRADA_SAIDA:         return SAIDA;
            case SAIDA:                 return NENHUM;
            case ENTRADA_OVERALL:       return SAIDA_OVERALL;
            case ENTRADA_SAIDA_OVERALL: return SAIDA_OVERALL;
            case SAIDA_OVERALL:         return NENHUM;
            default:                    return NENHUM;
        }
    }

    public String nomeBonito() {
        switch (this) {
            case NENHUM:               return Lingua.t("DESCONECTADO", "DISCONNECTED");
            case TUBO:                 return Lingua.t("TUBO", "PIPE");
            case ENTRADA:              return Lingua.t("ENTRADA", "INPUT");
            case SAIDA:                return Lingua.t("SAIDA", "OUTPUT");
            case ENTRADA_SAIDA:        return Lingua.t("ENTRADA/SAIDA", "IN/OUT");
            case ENTRADA_OVERALL:      return Lingua.t("ENTRADA + REDE", "INPUT + NET");
            case SAIDA_OVERALL:        return Lingua.t("SAIDA + REDE", "OUTPUT + NET");
            case ENTRADA_SAIDA_OVERALL:return Lingua.t("E/S + REDE", "I/O + NET");
            case ENTRADA_OVER:         return Lingua.t("ENTRADA", "INPUT");
            default:                   return name();
        }
    }
}