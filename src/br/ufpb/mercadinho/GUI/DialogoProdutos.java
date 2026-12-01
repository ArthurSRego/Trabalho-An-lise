package br.ufpb.mercadinho.GUI;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.regex.Pattern;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.RowFilter;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import br.ufpb.mercadinho.dominio.Produto;

/**
 * F3 - Consulta de produtos. Digite parte do código ou do nome; as setas
 * escolhem a linha e Enter devolve o código para o campo do caixa.
 */
public class DialogoProdutos extends JDialog {

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[] {"Código", "Produto", "Preço", "Disponível", "Mínimo", "Situação"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = TemaCaixa.tabela(modelo, 2, 3, 4);
    private final TableRowSorter<DefaultTableModel> filtro;   // criado depois que a tabela é preenchida
    private final JTextField busca = TemaCaixa.campo(20);
    private String codigoEscolhido;

    public DialogoProdutos(JFrame dono, List<Produto> produtos) {
        super(dono, "Consulta de produtos (F3)", true);

        for (Produto p : produtos) {
            modelo.addRow(new Object[] {p.getCodigo(), p.getNome(), p.getPreco(), p.getEstoqueDisponivel(),
                    p.getEstoqueMinimo(), p.atingiuEstoqueMinimo() ? "Repor" : "OK"});
        }
        filtro = new TableRowSorter<>(modelo);
        for (int i = 0; i < modelo.getColumnCount(); i++) {
            filtro.setSortable(i, false);
        }
        tabela.setRowSorter(filtro);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(320);

        JPanel conteudo = new JPanel(new BorderLayout(0, 12));
        conteudo.setBackground(TemaCaixa.FUNDO);
        conteudo.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel topo = new JPanel(new BorderLayout(0, 6));
        topo.setOpaque(false);
        topo.add(TemaCaixa.rotulo("Buscar por código ou nome  (setas escolhem, Enter usa o produto)",
                TemaCaixa.fonteNegrito(13), TemaCaixa.TEXTO_SUAVE), BorderLayout.NORTH);
        topo.add(busca, BorderLayout.CENTER);
        conteudo.add(topo, BorderLayout.NORTH);
        conteudo.add(TemaCaixa.rolagem(tabela), BorderLayout.CENTER);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        TemaCaixa.Botao fechar = TemaCaixa.botaoContorno("Fechar   (Esc)", TemaCaixa.TEXTO);
        TemaCaixa.Botao usar = TemaCaixa.botao("Usar este produto   (Enter)", TemaCaixa.VERDE);
        fechar.addActionListener(e -> dispose());
        usar.addActionListener(e -> usarSelecionado());
        botoes.add(fechar);
        botoes.add(usar);
        conteudo.add(botoes, BorderLayout.SOUTH);
        setContentPane(conteudo);

        TemaCaixa.aoDigitar(busca, this::filtrar);
        busca.addActionListener(e -> usarSelecionado());
        busca.getInputMap().put(KeyStroke.getKeyStroke("DOWN"), "descer");
        busca.getInputMap().put(KeyStroke.getKeyStroke("UP"), "subir");
        busca.getActionMap().put("descer", acao(() -> moverSelecao(1)));
        busca.getActionMap().put("subir", acao(() -> moverSelecao(-1)));
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    usarSelecionado();
                }
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "fechar");
        getRootPane().getActionMap().put("fechar", acao(this::dispose));

        TemaCaixa.focarAoAbrir(busca);
        if (tabela.getRowCount() > 0) {
            tabela.setRowSelectionInterval(0, 0);
        }
        setSize(880, 540);
        setLocationRelativeTo(dono);
    }

    /** Abre a janela e espera. @return o código escolhido, ou null se fechou sem escolher. */
    public String escolher() {
        setVisible(true);
        return codigoEscolhido;
    }

    private void filtrar() {
        String texto = busca.getText().trim();
        tabela.clearSelection();
        filtro.setRowFilter(texto.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(texto), 0, 1));
        if (tabela.getRowCount() > 0) {
            tabela.setRowSelectionInterval(0, 0);
        }
    }

    private void moverSelecao(int passo) {
        int total = tabela.getRowCount();
        if (total == 0) {
            return;
        }
        int linha = Math.max(0, Math.min(total - 1, tabela.getSelectedRow() + passo));
        tabela.setRowSelectionInterval(linha, linha);
        tabela.scrollRectToVisible(tabela.getCellRect(linha, 0, true));
    }

    private void usarSelecionado() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            Toolkit.getDefaultToolkit().beep();
            return;
        }
        codigoEscolhido = (String) modelo.getValueAt(tabela.convertRowIndexToModel(linha), 0);
        dispose();
    }

    private static AbstractAction acao(Runnable corpo) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                corpo.run();
            }
        };
    }
}
