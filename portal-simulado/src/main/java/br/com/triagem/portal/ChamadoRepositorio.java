package br.com.triagem.portal;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Fila fixa em memória: todo mundo que clonar o projeto vê exatamente os mesmos 10 chamados. */
@Repository
public class ChamadoRepositorio {

    private static final List<Chamado> PENDENTES = List.of(
            new Chamado("CH-1001", "ERP fora do ar em todas as filiais", "Marina Lopes", "Operações",
                    LocalDateTime.of(2026, 3, 2, 8, 5),
                    "Desde as 7h40 o sistema ERP está fora do ar em todas as filiais. O faturamento está parado e "
                            + "nenhum pedido pode ser emitido. O servidor responde com erro 500 em qualquer tela."),
            new Chamado("CH-1002", "Boleto do fornecedor vence hoje", "Carlos Menezes", "Contas a Pagar",
                    LocalDateTime.of(2026, 3, 2, 8, 30),
                    "O boleto da Papelaria Central, no valor de R$ 4.870,00, vence hoje e ainda não foi liberado "
                            + "para pagamento. Se não for pago, haverá cobrança de multa de 2% e juros."),
            new Chamado("CH-1003", "Intimação com prazo de 24 horas", "Renata Assis", "Jurídico",
                    LocalDateTime.of(2026, 3, 2, 9, 12),
                    "Recebemos uma intimação referente a processo judicial trabalhista, com liminar que determina a "
                            + "apresentação de documentos em prazo de 24 horas. O advogado externo já foi avisado."),
            new Chamado("CH-1004", "Cliente ameaça cancelar contrato por descaso", "Paulo Nogueira", "Atendimento",
                    LocalDateTime.of(2026, 3, 2, 9, 45),
                    "Reclamação urgente: a cliente Distribuidora Horizonte está insatisfeita, abriu três protocolos "
                            + "sem resposta, classificou o atendimento como inaceitável e quer cancelar o serviço."),
            new Chamado("CH-1005", "Dúvida sobre instalação de impressora", "Juliana Prado", "Recursos Humanos",
                    LocalDateTime.of(2026, 3, 2, 10, 3),
                    "Tenho uma dúvida sobre como configurar a impressora nova do RH no meu computador. "
                            + "Não tem pressa, pode ser quando possível."),
            new Chamado("CH-1006", "Reembolso de despesas de viagem", "Felipe Andrade", "Comercial",
                    LocalDateTime.of(2026, 3, 2, 10, 40),
                    "Solicito o reembolso das despesas da viagem a Curitiba, no total de R$ 1.236,50. "
                            + "As notas fiscais estão digitalizadas e anexadas ao pedido de pagamento."),
            new Chamado("CH-1007", "Revisão de cláusula de confidencialidade", "Beatriz Moura", "Compras",
                    LocalDateTime.of(2026, 3, 2, 11, 15),
                    "Precisamos da revisão da cláusula de confidencialidade do contrato com a transportadora, "
                            + "incluindo a adequação à LGPD, antes da renovação prevista para o próximo mês."),
            new Chamado("CH-1008", "Acesso à VPN bloqueado", "André Siqueira", "Vendas Externas",
                    LocalDateTime.of(2026, 3, 2, 13, 20),
                    "Meu acesso à VPN foi bloqueado após a troca de senha. Estou em visita a clientes e não consigo "
                            + "abrir o sistema de pedidos. O erro exibido é 'credencial expirada'."),
            new Chamado("CH-1009", "Cobrança em duplicidade na fatura", "Sônia Ribeiro", "Financeiro",
                    LocalDateTime.of(2026, 3, 2, 14, 2),
                    "A fatura de fevereiro do serviço de telefonia veio com cobrança em duplicidade. "
                            + "Solicitamos o estorno do valor de R$ 689,90 e a emissão de uma nova nota fiscal."),
            new Chamado("CH-1010", "Reclamação urgente: entrega atrasada pela terceira vez", "Tiago Farias",
                    "Pós-venda", LocalDateTime.of(2026, 3, 2, 15, 37),
                    "O cliente registrou reclamação porque a entrega atrasou pela terceira vez no mês. Considera o "
                            + "atendimento péssimo, exige retorno ainda hoje e informou que vai expor o caso nas redes."));

    public List<Chamado> listarPendentes() {
        return PENDENTES;
    }

    public Optional<Chamado> buscarPorNumero(String numero) {
        return PENDENTES.stream().filter(chamado -> chamado.numero().equals(numero)).findFirst();
    }
}
