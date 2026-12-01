package br.ufpb.mercadinho.GUI;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import br.ufpb.mercadinho.dominio.Produto;
import br.ufpb.mercadinho.excecao.PersistenciaException;
import br.ufpb.mercadinho.excecao.RegraDeNegocioException;
import br.ufpb.mercadinho.servico.MercadinhoFacade;

/**
 * F9 - Produtos e estoque (UC04, somente GERENTE).
 * A permissão é conferida pelos serviços; esta janela só mostra e pergunta.
 */
public class DialogoEstoque extends JDialog {

    private final MercadinhoFacade facade;
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[] {"Código", "Produto", "Preço", "Físico", "Reservado", "Disponível", "Mínimo", "Situação"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = TemaCaixa.tabela(modelo, 2, 3, 4, 5, 6);
    private final JCheckBox somenteParaRepor = new JCheckBox("Somente produtos para repor (relatório de reposição)");
    private final JLabel aviso = new JLabel(" ");

    public DialogoEstoque(JFrame dono, MercadinhoFacade facade) {
        super(dono, "Produtos e estoque - gerente (F9)", true);
        this.facade = facade;

        tabela.getColumnModel().getColumn(1).setPreferredWidth(280);
        somenteParaRepor.setOpaque(false);
        somenteParaRepor.setFocusable(false);
        somenteParaRepor.addActionListener(e -> carregar());

        JPanel conteudo = new JPanel(new BorderLayout(0, 12));
        conteudo.setBackground(TemaCaixa.FUNDO);
        conteudo.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(TemaCaixa.rotulo("Produtos e estoque", TemaCaixa.fonteNegrito(20), TemaCaixa.TEXTO), BorderLayout.WEST);
        topo.add(somenteParaRepor, BorderLayout.EAST);
        conteudo.add(topo, BorderLayout.NORTH);
        conteudo.add(TemaCaixa.rolagem(tabela), BorderLayout.CENTER);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(botao(TemaCaixa.botao("Novo produto", TemaCaixa.VERDE), this::novoProduto));
        botoes.add(botao(TemaCaixa.botao("Entrada de mercadoria", TemaCaixa.AZUL), this::entrada));
        botoes.add(botao(TemaCaixa.botaoContorno("Alterar preço", TemaCaixa.TEXTO), this::alterarPreco));
        botoes.add(botao(TemaCaixa.botaoContorno("Saída / perda", TemaCaixa.VERMELHO), this::saida));
        TemaCaixa.Botao fechar = TemaCaixa.botaoContorno("Fechar   (Esc)", TemaCaixa.TEXTO);
        fechar.addActionListener(e -> dispose());
        botoes.add(fechar);

        aviso.setOpaque(true);
        aviso.setFont(TemaCaixa.fonteNegrito(14));
        aviso.setBorder(new EmptyBorder(8, 14, 8, 14));
        aviso.setBackground(TemaCaixa.FUNDO);
        aviso.setForeground(TemaCaixa.TEXTO_SUAVE);
        aviso.setText("Selecione um produto na tabela e escolha a ação. Itens em \"Repor\" estão no mínimo ou abaixo.");

        JPanel rodape = new JPanel(new BorderLayout(0, 10));
        rodape.setOpaque(false);
        rodape.add(aviso, BorderLayout.NORTH);
        rodape.add(botoes, BorderLayout.CENTER);
        conteudo.add(rodape, BorderLayout.SOUTH);
        setContentPane(conteudo);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "fechar");
        getRootPane().getActionMap().put("fechar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        carregar();
        if (tabela.getRowCount() > 0) {
            tabela.setRowSelectionInterval(0, 0);
        }
        setSize(1040, 600);
        setLocationRelativeTo(dono);
    }

    private TemaCaixa.Botao botao(TemaCaixa.Botao botao, Runnable acao) {
        botao.addActionListener(e -> executar(acao));
        return botao;
    }

    private void executar(Runnable acao) {
        try {
            acao.run();
        } catch (TemaCaixa.Cancelado e) {
            // desistiu na pergunta: nada a fazer
        } catch (RegraDeNegocioException e) {
            avisar(e.getMessage(), true);
        } catch (PersistenciaException e) {
            avisar("Falha ao gravar os dados: " + e.getMessage(), true);
        }
        carregar();
    }

    private void carregar() {
        String selecionado = codigoSelecionado();
        modelo.setRowCount(0);
        List<Produto> lista = somenteParaRepor.isSelected() ? facade.listarProdutosParaRepor() : facade.listarProdutos();
        for (Produto p : lista) {
            modelo.addRow(new Object[] {p.getCodigo(), p.getNome(), p.getPreco(), p.getEstoqueFisico(),
                    p.getEstoqueReservado(), p.getEstoqueDisponivel(), p.getEstoqueMinimo(),
                    p.atingiuEstoqueMinimo() ? "Repor" : "OK"});
        }
        for (int i = 0; i < modelo.getRowCount(); i++) {
            if (modelo.getValueAt(i, 0).equals(selecionado)) {
                tabela.setRowSelectionInterval(i, i);
            }
        }
    }

    // ------------------------------------------------------------------
    // Ações
    // ------------------------------------------------------------------

    private void novoProduto() {
        JTextField codigo = TemaCaixa.campo(15);
        JTextField nome = TemaCaixa.campo(15);
        JTextField preco = TemaCaixa.campo(15);
        JTextField estoqueInicial = TemaCaixa.campo(15);
        JTextField estoqueMinimo = TemaCaixa.campo(15);
        TemaCaixa.perguntar(this, "Novo produto",
                TemaCaixa.formulario(new String[] {"Código", "Nome", "Preço (R$)", "Estoque inicial", "Estoque mínimo"},
                        new JComponent[] {codigo, nome, preco, estoqueInicial, estoqueMinimo}),
                codigo);
        Produto produto = facade.cadastrarProduto(codigo.getText(), nome.getText(),
                TemaCaixa.paraCentavos(preco.getText()),
                TemaCaixa.paraInteiro(estoqueInicial.getText(), "Estoque inicial"),
                TemaCaixa.paraInteiro(estoqueMinimo.getText(), "Estoque mínimo"));
        avisar("Produto " + produto + " cadastrado.", false);
    }

    private void alterarPreco() {
        Produto produto = produtoSelecionado();
        JTextField preco = TemaCaixa.campo(15);
        preco.setText(TemaCaixa.paraTextoDeValor(produto.getPreco().getCentavos()));
        TemaCaixa.perguntar(this, "Alterar preço - " + produto,
                TemaCaixa.formulario(new String[] {"Novo preço (R$)"}, new JComponent[] {preco}), preco);
        Produto atualizado = facade.alterarPreco(produto.getCodigo(), TemaCaixa.paraCentavos(preco.getText()));
        avisar("Novo preço de " + atualizado + ": " + atualizado.getPreco()
                + ". Itens já incluídos em pedidos mantêm o preço antigo.", false);
    }

    private void entrada() {
        Produto produto = produtoSelecionado();
        JTextField quantidade = TemaCaixa.campo(15);
        TemaCaixa.perguntar(this, "Entrada de mercadoria - " + produto,
                TemaCaixa.formulario(new String[] {"Quantidade que chegou"}, new JComponent[] {quantidade}), quantidade);
        Produto atualizado = facade.registrarEntradaDeEstoque(produto.getCodigo(),
                TemaCaixa.paraInteiro(quantidade.getText(), "Quantidade"));
        avisar("Entrada registrada. " + atualizado + " agora tem " + atualizado.getEstoqueFisico()
                + " no estoque físico.", false);
    }

    private void saida() {
        Produto produto = produtoSelecionado();
        JTextField quantidade = TemaCaixa.campo(15);
        TemaCaixa.perguntar(this, "Saída / perda - " + produto,
                TemaCaixa.formulario(new String[] {"Quantidade perdida/retirada"}, new JComponent[] {quantidade}),
                quantidade);
        Produto atualizado = facade.registrarSaidaDeEstoque(produto.getCodigo(),
                TemaCaixa.paraInteiro(quantidade.getText(), "Quantidade"));
        avisar("Saída registrada. " + atualizado + " agora tem " + atualizado.getEstoqueFisico()
                + " no estoque físico.", false);
    }

    // ------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------

    private String codigoSelecionado() {
        int linha = tabela.getSelectedRow();
        return linha < 0 ? null : (String) modelo.getValueAt(linha, 0);
    }

    private Produto produtoSelecionado() {
        String codigo = codigoSelecionado();
        if (codigo == null) {
            throw new RegraDeNegocioException("Selecione um produto na tabela.");
        }
        for (Produto produto : facade.listarProdutos()) {
            if (produto.getCodigo().equals(codigo)) {
                return produto;
            }
        }
        throw new RegraDeNegocioException("Produto " + codigo + " não encontrado.");
    }

    private void avisar(String texto, boolean erro) {
        aviso.setText(texto);
        aviso.setBackground(erro ? TemaCaixa.VERMELHO_FUNDO : TemaCaixa.VERDE_FUNDO);
        aviso.setForeground(erro ? TemaCaixa.VERMELHO : TemaCaixa.VERDE);
        if (erro) {
            Toolkit.getDefaultToolkit().beep();
        }
    }
}
