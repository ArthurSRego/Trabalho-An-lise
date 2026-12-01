package br.ufpb.mercadinho.GUI;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.RowFilter;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import br.ufpb.mercadinho.dominio.pedido.*;

/**
 * F6 - Pedidos registrados (os mais novos primeiro), com filtro por status.
 * Enter ou duplo clique carrega o pedido no caixa.
 */
public class DialogoPedidos extends JDialog {

    private static final int COLUNA_STATUS = 3;

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[] {"Nº", "Cliente", "Atendente", "Status", "Desconto", "Itens", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = TemaCaixa.tabela(modelo, 0, 5, 6);
    private final TableRowSorter<DefaultTableModel> filtro;   // criado depois que a tabela é preenchida
    private final JComboBox<String> status = new JComboBox<>();
    private Integer numeroEscolhido;

    public DialogoPedidos(JFrame dono, List<Pedido> pedidos) {
        super(dono, "Pedidos (F6)", true);

        for (int i = pedidos.size() - 1; i >= 0; i--) {
            Pedido p = pedidos.get(i);
            modelo.addRow(new Object[] {p.getNumero(), p.getCliente(), p.getLoginAtendente(), p.getStatus().name(),
                    p.getPoliticaDesconto().getCodigo(), p.getItens().size(), p.getTotal()});
        }
        filtro = new TableRowSorter<>(modelo);
        for (int i = 0; i < modelo.getColumnCount(); i++) {
            filtro.setSortable(i, false);
        }
        tabela.setRowSorter(filtro);
        tabela.getColumnModel().getColumn(0).setPreferredWidth(50);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(240);

        status.addItem("Todos");
        for (StatusPedido s : StatusPedido.values()) {
            status.addItem(s.name());
        }
        status.setFocusable(false);
        status.addActionListener(e -> filtrar());

        JPanel conteudo = new JPanel(new BorderLayout(0, 12));
        conteudo.setBackground(TemaCaixa.FUNDO);
        conteudo.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel topo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        topo.setOpaque(false);
        topo.add(TemaCaixa.rotulo("Mostrar:", TemaCaixa.fonteNegrito(14), TemaCaixa.TEXTO));
        topo.add(status);
        topo.add(TemaCaixa.rotulo("   Setas escolhem, Enter abre o pedido no caixa.", TemaCaixa.fonte(13),
                TemaCaixa.TEXTO_SUAVE));
        conteudo.add(topo, BorderLayout.NORTH);
        conteudo.add(TemaCaixa.rolagem(tabela), BorderLayout.CENTER);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        TemaCaixa.Botao fechar = TemaCaixa.botaoContorno("Fechar   (Esc)", TemaCaixa.TEXTO);
        TemaCaixa.Botao abrir = TemaCaixa.botao("Abrir no caixa   (Enter)", TemaCaixa.VERDE);
        fechar.addActionListener(e -> dispose());
        abrir.addActionListener(e -> abrirSelecionado());
        botoes.add(fechar);
        botoes.add(abrir);
        conteudo.add(botoes, BorderLayout.SOUTH);
        setContentPane(conteudo);

        tabela.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ENTER"), "abrir");
        tabela.getActionMap().put("abrir", acao(this::abrirSelecionado));
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    abrirSelecionado();
                }
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "fechar");
        getRootPane().getActionMap().put("fechar", acao(this::dispose));

        TemaCaixa.focarAoAbrir(tabela);
        if (tabela.getRowCount() > 0) {
            tabela.setRowSelectionInterval(0, 0);
        }
        setSize(960, 540);
        setLocationRelativeTo(dono);
    }

    /** Abre a janela e espera. @return o número escolhido, ou null se fechou sem escolher. */
    public Integer escolher() {
        setVisible(true);
        return numeroEscolhido;
    }

    private void filtrar() {
        String escolhido = (String) status.getSelectedItem();
        tabela.clearSelection();
        filtro.setRowFilter("Todos".equals(escolhido) ? null
                : RowFilter.regexFilter("^" + escolhido + "$", COLUNA_STATUS));
        if (tabela.getRowCount() > 0) {
            tabela.setRowSelectionInterval(0, 0);
        }
    }

    private void abrirSelecionado() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            Toolkit.getDefaultToolkit().beep();
            return;
        }
        numeroEscolhido = (Integer) modelo.getValueAt(tabela.convertRowIndexToModel(linha), 0);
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
