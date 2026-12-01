package br.ufpb.mercadinho.GUI;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;

import br.ufpb.mercadinho.dominio.desconto.*;
import br.ufpb.mercadinho.dominio.financeiro.*;
import br.ufpb.mercadinho.dominio.pedido.*;
import br.ufpb.mercadinho.dominio.usuario.*;
import br.ufpb.mercadinho.dominio.valor.*;
import br.ufpb.mercadinho.dominio.*;
import br.ufpb.mercadinho.excecao.PersistenciaException;
import br.ufpb.mercadinho.excecao.RegraDeNegocioException;
import br.ufpb.mercadinho.servico.MercadinhoFacade;
import br.ufpb.mercadinho.servico.observador.ObservadorEstoque;
import br.ufpb.mercadinho.servico.observador.ObservadorPedido;


public class TelaCaixa extends JFrame implements ObservadorPedido, ObservadorEstoque {

    private enum TipoMensagem { SUCESSO, INFO, ERRO }

    private static final DateTimeFormatter FORMATO_RELOGIO = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss");

    private static final Pattern QUANTIDADE_VEZES_CODIGO = Pattern.compile("^(\\d{1,6})\\s*[*xX]\\s*(\\S+)$");

    private final MercadinhoFacade facade;
    private final CardLayout telas = new CardLayout();
    private final JPanel raiz = new JPanel(telas);

    private Pedido pedidoAtual;
    private String codigoDoUltimoItem;
    private List<Produto> produtos = new ArrayList<>();
    private final List<String> alertas = new ArrayList<>();

    private final JTextField campoLogin = TemaCaixa.campo(20);
    private final JLabel erroLogin = TemaCaixa.rotulo(" ", TemaCaixa.fonte(14), TemaCaixa.VERMELHO);
    private final JLabel usuariosDeTeste = TemaCaixa.rotulo(" ", TemaCaixa.fonte(13), TemaCaixa.TEXTO_SUAVE);

    private final JLabel operador = TemaCaixa.rotulo(" ", TemaCaixa.fonte(15), Color.WHITE);
    private final JLabel relogio = TemaCaixa.rotulo(" ", TemaCaixa.fonteVisor(15), TemaCaixa.MARCA_CLARA);

    private final DefaultTableModel cupom = new DefaultTableModel(
            new String[] {"Item", "Código", "Descrição", "Qtd", "Valor unit.", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabelaCupom = TemaCaixa.tabela(cupom, 3, 4, 5);
    private final JLabel tituloPedido = TemaCaixa.rotulo(" ", TemaCaixa.fonteNegrito(20), TemaCaixa.TEXTO);
    private final JLabel detalhePedido = TemaCaixa.rotulo(" ", TemaCaixa.fonte(15), TemaCaixa.TEXTO_SUAVE);
    private final JLabel seloStatus = TemaCaixa.selo();

    private final JTextField campoQuantidade = TemaCaixa.campo(24);
    private final JTextField campoCodigo = TemaCaixa.campo(24);
    private final JLabel previa = TemaCaixa.rotulo(" ", TemaCaixa.fonte(14), TemaCaixa.TEXTO_SUAVE);

    private final JLabel ultimoItemNome = TemaCaixa.rotulo(" ", TemaCaixa.fonteNegrito(19), TemaCaixa.TEXTO);
    private final JLabel ultimoItemConta = TemaCaixa.rotulo(" ", TemaCaixa.fonte(16), TemaCaixa.TEXTO_SUAVE);
    private final JLabel valorSubtotal = TemaCaixa.rotulo(" ", TemaCaixa.fonteNegrito(18), TemaCaixa.TEXTO);
    private final JLabel rotuloDesconto = TemaCaixa.rotulo(" ", TemaCaixa.fonte(15), TemaCaixa.TEXTO_SUAVE);
    private final JLabel valorDesconto = TemaCaixa.rotulo(" ", TemaCaixa.fonteNegrito(18), TemaCaixa.VERDE);
    private final JLabel valorTotal = TemaCaixa.rotulo(" ", TemaCaixa.fonteVisor(50), TemaCaixa.VISOR_TEXTO);
    private final JLabel situacaoCobranca = TemaCaixa.rotulo(" ", TemaCaixa.fonte(14), TemaCaixa.MARCA_CLARA);
    private final TemaCaixa.Botao botaoConfirmar = TemaCaixa.botao("F4   Confirmar pedido", TemaCaixa.AZUL);
    private final TemaCaixa.Botao botaoReceber = TemaCaixa.botao("F5   Receber e entregar", TemaCaixa.VERDE);
    private final TemaCaixa.Botao botaoCancelar = TemaCaixa.botaoContorno("F8   Cancelar pedido", TemaCaixa.VERMELHO);

    // Rodapé
    private final JLabel barraAlertas = new JLabel(" ");
    private final JLabel barraMensagem = new JLabel(" ");

    public TelaCaixa(MercadinhoFacade facade) {
        super("Mercadinho Bom Jesus - Caixa");
        this.facade = facade;

        raiz.add(montarTelaDeLogin(), "login");
        raiz.add(montarTelaDeCaixa(), "caixa");
        setContentPane(raiz);
        configurarTeclas();

        relogio.setText(LocalDateTime.now().format(FORMATO_RELOGIO));
        new Timer(1000, e -> relogio.setText(LocalDateTime.now().format(FORMATO_RELOGIO))).start();

        // Sempre que a janela do caixa volta a ficar ativa (ex.: depois de fechar um diálogo),
        // o cursor volta para o campo de código.
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                if (facade.getUsuarioLogado() != null) {
                    devolverFocoAoCodigo();
                }
            }
        });

        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    // ==================================================================
    // Montagem das telas
    // ==================================================================

    private JPanel montarTelaDeLogin() {
        JPanel fundo = new JPanel(new GridBagLayout());
        fundo.setBackground(TemaCaixa.MARCA);

        TemaCaixa.Cartao cartao = new TemaCaixa.Cartao(null, TemaCaixa.SUPERFICIE, null);
        cartao.setLayout(new BoxLayout(cartao, BoxLayout.Y_AXIS));
        cartao.setBorder(new EmptyBorder(36, 40, 36, 40));

        JLabel marca = TemaCaixa.rotulo("Mercadinho Bom Jesus", TemaCaixa.fonteNegrito(28), TemaCaixa.MARCA);
        JLabel subtitulo = TemaCaixa.rotulo("Abertura de caixa", TemaCaixa.fonte(16), TemaCaixa.TEXTO_SUAVE);
        JLabel rotuloOperador = TemaCaixa.rotulo("Operador", TemaCaixa.fonteNegrito(14), TemaCaixa.TEXTO);
        campoLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, campoLogin.getPreferredSize().height));
        campoLogin.addActionListener(e -> entrar());

        TemaCaixa.Botao entrar = TemaCaixa.botao("Entrar   (Enter)", TemaCaixa.VERDE);
        entrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        entrar.addActionListener(e -> entrar());

        JComponent[] itens = {marca, subtitulo, rotuloOperador, campoLogin, usuariosDeTeste, erroLogin, entrar};
        for (JComponent item : itens) {
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        cartao.add(marca);
        cartao.add(Box.createVerticalStrut(4));
        cartao.add(subtitulo);
        cartao.add(Box.createVerticalStrut(30));
        cartao.add(rotuloOperador);
        cartao.add(Box.createVerticalStrut(6));
        cartao.add(campoLogin);
        cartao.add(Box.createVerticalStrut(8));
        cartao.add(usuariosDeTeste);
        cartao.add(Box.createVerticalStrut(6));
        cartao.add(erroLogin);
        cartao.add(Box.createVerticalStrut(18));
        cartao.add(entrar);
        cartao.setPreferredSize(new Dimension(460, cartao.getPreferredSize().height));

        fundo.add(cartao);
        return fundo;
    }

    private JPanel montarTelaDeCaixa() {
        JPanel tela = new JPanel(new BorderLayout());
        tela.setBackground(TemaCaixa.FUNDO);
        tela.add(montarCabecalho(), BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(16, 0));
        centro.setOpaque(false);
        centro.setBorder(new EmptyBorder(16, 16, 14, 16));
        centro.add(montarCupom(), BorderLayout.CENTER);
        centro.add(montarColunaDireita(), BorderLayout.EAST);
        tela.add(centro, BorderLayout.CENTER);

        tela.add(montarRodape(), BorderLayout.SOUTH);
        return tela;
    }

    private JPanel montarCabecalho() {
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setBackground(TemaCaixa.MARCA);
        cabecalho.setBorder(new EmptyBorder(12, 20, 12, 20));

        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        esquerda.setOpaque(false);
        esquerda.add(TemaCaixa.rotulo("MERCADINHO BOM JESUS", TemaCaixa.fonteNegrito(20), Color.WHITE));
        JLabel numeroDoCaixa = TemaCaixa.rotulo("CAIXA 01", TemaCaixa.fonteNegrito(12), TemaCaixa.MARCA);
        numeroDoCaixa.setOpaque(true);
        numeroDoCaixa.setBackground(TemaCaixa.MARCA_CLARA);
        numeroDoCaixa.setBorder(new EmptyBorder(4, 10, 4, 10));
        esquerda.add(numeroDoCaixa);

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 0));
        direita.setOpaque(false);
        direita.add(operador);
        direita.add(relogio);

        cabecalho.add(esquerda, BorderLayout.WEST);
        cabecalho.add(direita, BorderLayout.EAST);
        return cabecalho;
    }

    private JPanel montarCupom() {
        TemaCaixa.Cartao cartao = TemaCaixa.cartao(new BorderLayout(0, 14));

        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        JPanel titulos = new JPanel();
        titulos.setOpaque(false);
        titulos.setLayout(new BoxLayout(titulos, BoxLayout.Y_AXIS));
        titulos.add(tituloPedido);
        titulos.add(Box.createVerticalStrut(2));
        titulos.add(detalhePedido);
        JPanel lugarDoSelo = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        lugarDoSelo.setOpaque(false);
        lugarDoSelo.add(seloStatus);
        topo.add(titulos, BorderLayout.CENTER);
        topo.add(lugarDoSelo, BorderLayout.EAST);
        cartao.add(topo, BorderLayout.NORTH);

        tabelaCupom.setFocusable(false);   // o teclado continua no campo de código
        int[] larguras = {60, 90, 380, 70, 120, 130};
        for (int i = 0; i < larguras.length; i++) {
            tabelaCupom.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        cartao.add(TemaCaixa.rolagem(tabelaCupom), BorderLayout.CENTER);
        cartao.add(montarEntrada(), BorderLayout.SOUTH);
        return cartao;
    }

    private JPanel montarEntrada() {
        JPanel entrada = new JPanel(new GridBagLayout());
        entrada.setOpaque(false);
        entrada.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, TemaCaixa.BORDA), new EmptyBorder(12, 0, 0, 0)));

        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 4, 10);
        c.gridy = 0;
        c.gridx = 0;
        entrada.add(TemaCaixa.rotulo("Qtd", TemaCaixa.fonteNegrito(13), TemaCaixa.TEXTO_SUAVE), c);
        c.gridx = 1;
        entrada.add(TemaCaixa.rotulo("Código do produto", TemaCaixa.fonteNegrito(13), TemaCaixa.TEXTO_SUAVE), c);

        c.gridy = 1;
        c.gridx = 0;
        c.fill = GridBagConstraints.BOTH;
        campoQuantidade.setText("1");
        campoQuantidade.setHorizontalAlignment(SwingConstants.CENTER);
        campoQuantidade.setPreferredSize(new Dimension(84, 52));
        entrada.add(campoQuantidade, c);

        c.gridx = 1;
        c.weightx = 1;
        campoCodigo.setPreferredSize(new Dimension(300, 52));
        entrada.add(campoCodigo, c);

        c.gridx = 2;
        c.weightx = 0;
        c.insets = new Insets(0, 0, 4, 0);
        TemaCaixa.Botao adicionar = TemaCaixa.botao("Adicionar   (Enter)", TemaCaixa.MARCA);
        adicionar.addActionListener(e -> executar(this::adicionarItem));
        entrada.add(adicionar, c);

        c.gridy = 2;
        c.gridx = 0;
        c.gridwidth = 3;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(8, 0, 0, 0);
        entrada.add(previa, c);

        campoCodigo.addActionListener(e -> executar(this::adicionarItem));
        campoQuantidade.addActionListener(e -> campoCodigo.requestFocusInWindow());
        TemaCaixa.aoDigitar(campoCodigo, this::atualizarPrevia);
        return entrada;
    }

    private JPanel montarColunaDireita() {
        JPanel coluna = new JPanel();
        coluna.setOpaque(false);
        coluna.setLayout(new BoxLayout(coluna, BoxLayout.Y_AXIS));
        coluna.setPreferredSize(new Dimension(410, 0));

        TemaCaixa.Cartao ultimoItem = TemaCaixa.cartao(new GridLayout(3, 1, 0, 4));
        ultimoItem.add(TemaCaixa.rotulo("ÚLTIMO ITEM", TemaCaixa.fonteNegrito(12), TemaCaixa.TEXTO_SUAVE));
        ultimoItem.add(ultimoItemNome);
        ultimoItem.add(ultimoItemConta);

        TemaCaixa.Cartao valores = TemaCaixa.cartao(new GridLayout(2, 2, 0, 10));
        valorSubtotal.setHorizontalAlignment(SwingConstants.RIGHT);
        valorDesconto.setHorizontalAlignment(SwingConstants.RIGHT);
        valores.add(TemaCaixa.rotulo("Subtotal", TemaCaixa.fonte(15), TemaCaixa.TEXTO_SUAVE));
        valores.add(valorSubtotal);
        valores.add(rotuloDesconto);
        valores.add(valorDesconto);

        TemaCaixa.Cartao visor = new TemaCaixa.Cartao(new BorderLayout(0, 6), TemaCaixa.VISOR, null);
        visor.setBorder(new EmptyBorder(16, 20, 16, 20));
        valorTotal.setHorizontalAlignment(SwingConstants.RIGHT);
        visor.add(TemaCaixa.rotulo("TOTAL A PAGAR", TemaCaixa.fonteNegrito(13), TemaCaixa.MARCA_CLARA), BorderLayout.NORTH);
        visor.add(valorTotal, BorderLayout.CENTER);
        visor.add(situacaoCobranca, BorderLayout.SOUTH);

        JPanel botoes = new JPanel(new GridLayout(3, 1, 0, 10));
        botoes.setOpaque(false);
        for (TemaCaixa.Botao botao : new TemaCaixa.Botao[] {botaoConfirmar, botaoReceber, botaoCancelar}) {
            botao.setPreferredSize(new Dimension(100, 54));
            botao.setFont(TemaCaixa.fonteNegrito(16));
            botoes.add(botao);
        }
        botaoConfirmar.addActionListener(e -> executar(this::confirmar));
        botaoReceber.addActionListener(e -> executar(this::receber));
        botaoCancelar.addActionListener(e -> executar(this::cancelar));

        JComponent[] blocos = {ultimoItem, valores, visor, botoes};
        int[] espacos = {12, 12, 16, 0};
        for (int i = 0; i < blocos.length; i++) {
            blocos[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            blocos[i].setMaximumSize(new Dimension(Integer.MAX_VALUE, blocos[i].getPreferredSize().height));
            coluna.add(blocos[i]);
            if (espacos[i] > 0) {
                coluna.add(Box.createVerticalStrut(espacos[i]));
            }
        }
        coluna.add(Box.createVerticalGlue());
        return coluna;
    }

    private JPanel montarRodape() {
        JPanel rodape = new JPanel();
        rodape.setOpaque(false);
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.Y_AXIS));

        for (JLabel barra : new JLabel[] {barraAlertas, barraMensagem}) {
            barra.setOpaque(true);
            barra.setFont(TemaCaixa.fonteNegrito(15));
            barra.setBorder(new EmptyBorder(10, 20, 10, 20));
            barra.setAlignmentX(Component.LEFT_ALIGNMENT);
            barra.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        }
        barraAlertas.setBackground(TemaCaixa.AMBAR_FUNDO);
        barraAlertas.setForeground(TemaCaixa.AMBAR);
        barraAlertas.setVisible(false);
        barraMensagem.setBackground(TemaCaixa.CINZA_FUNDO);
        rodape.add(barraAlertas);
        rodape.add(barraMensagem);

        JPanel atalhos = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        atalhos.setBackground(TemaCaixa.ESCURO);
        atalhos.setBorder(new EmptyBorder(2, 12, 2, 12));
        atalhos.setAlignmentX(Component.LEFT_ALIGNMENT);
        atalhos.add(atalho("F2", "Nova venda", () -> executar(this::novaVenda)));
        atalhos.add(atalho("F3", "Produtos", () -> executar(this::consultarProdutos)));
        atalhos.add(atalho("F4", "Confirmar", () -> executar(this::confirmar)));
        atalhos.add(atalho("F5", "Receber", () -> executar(this::receber)));
        atalhos.add(atalho("F6", "Pedidos", () -> executar(this::abrirPedidos)));
        atalhos.add(atalho("F8", "Cancelar", () -> executar(this::cancelar)));
        atalhos.add(atalho("F9", "Estoque (gerente)", () -> executar(this::abrirEstoque)));
        atalhos.add(atalho("F10", "Trocar operador", () -> executar(this::trocarOperador)));
        atalhos.add(atalho("Esc", "Limpar", this::limparEntrada));
        atalhos.setMaximumSize(new Dimension(Integer.MAX_VALUE, atalhos.getPreferredSize().height));
        rodape.add(atalhos);
        return rodape;
    }

    /** "Etiqueta" de tecla de atalho, clicável com o mouse também. */
    private JComponent atalho(String tecla, String descricao, Runnable acao) {
        JPanel chip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chip.setOpaque(false);
        JLabel nomeDaTecla = TemaCaixa.rotulo(tecla, TemaCaixa.fonteNegrito(12), TemaCaixa.ESCURO);
        nomeDaTecla.setOpaque(true);
        nomeDaTecla.setBackground(Color.WHITE);
        nomeDaTecla.setBorder(new EmptyBorder(3, 7, 3, 7));
        chip.add(nomeDaTecla);
        chip.add(TemaCaixa.rotulo(descricao, TemaCaixa.fonte(13), new Color(0xCBD5E1)));
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (facade.getUsuarioLogado() != null) {
                    acao.run();
                }
            }
        });
        return chip;
    }

    private void configurarTeclas() {
        tecla("F2", this::novaVenda);
        tecla("F3", this::consultarProdutos);
        tecla("F4", this::confirmar);
        tecla("F5", this::receber);
        tecla("F6", this::abrirPedidos);
        tecla("F8", this::cancelar);
        tecla("F9", this::abrirEstoque);
        tecla("F10", this::trocarOperador);
        String esc = "ESCAPE";
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(esc), esc);
        getRootPane().getActionMap().put(esc, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                limparEntrada();
            }
        });
    }

    private void tecla(String nome, Runnable acao) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(nome), nome);
        getRootPane().getActionMap().put(nome, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (facade.getUsuarioLogado() != null) {   // as teclas só valem depois do login
                    executar(acao);
                }
            }
        });
    }

    // ==================================================================
    // Login
    // ==================================================================

    /** Mostra a tela de abertura de caixa. */
    public void mostrarLogin() {
        StringBuilder lista = new StringBuilder("Usuários de teste:");
        for (Usuario usuario : facade.listarUsuarios()) {
            lista.append("   ").append(usuario.getLogin()).append(" (").append(usuario.getPerfil()).append(")");
        }
        usuariosDeTeste.setText(lista.toString());
        campoLogin.setText("");
        erroLogin.setText(" ");
        telas.show(raiz, "login");
        SwingUtilities.invokeLater(campoLogin::requestFocusInWindow);
    }

    private void entrar() {
        try {
            Usuario usuario = facade.entrar(campoLogin.getText());
            operador.setText("Operador: " + usuario.getNome() + "  (" + usuario.getPerfil() + ")");
            pedidoAtual = null;
            codigoDoUltimoItem = null;
            alertas.clear();
            barraAlertas.setVisible(false);
            telas.show(raiz, "caixa");
            atualizarTela();
            mensagem("Caixa aberto. Bem-vindo(a), " + usuario.getNome()
                    + "! Digite o código do produto ou pressione F2.", TipoMensagem.SUCESSO);
            devolverFocoAoCodigo();
        } catch (RegraDeNegocioException e) {
            erroLogin.setText(e.getMessage());
            Toolkit.getDefaultToolkit().beep();
            campoLogin.selectAll();
        }
    }

    // ==================================================================
    // Ações do caixa (todas passam por executar)
    // ==================================================================

    /**
     * Roda uma ação do caixa: mostra qualquer erro na barra (com bipe),
     * depois recarrega a tela e devolve o cursor ao campo de código.
     */
    private void executar(Runnable acao) {
        alertas.clear();
        barraAlertas.setVisible(false);
        try {
            acao.run();
        } catch (TemaCaixa.Cancelado e) {
            // o operador desistiu na janela de pergunta: nada a fazer
        } catch (RegraDeNegocioException e) {
            mensagem(e.getMessage(), TipoMensagem.ERRO);
            campoCodigo.selectAll();
        } catch (PersistenciaException e) {
            mensagem("Falha ao gravar os dados: " + e.getMessage(), TipoMensagem.ERRO);
        }
        if (facade.getUsuarioLogado() != null) {
            atualizarTela();
            devolverFocoAoCodigo();
        }
    }

    /** O cursor do caixa mora no campo de código (inclusive depois de diálogos). */
    private void devolverFocoAoCodigo() {
        SwingUtilities.invokeLater(() -> {
            if (!campoCodigo.isFocusOwner()) {
                campoCodigo.requestFocus();
            }
        });
    }

    /** F2 - abre um pedido novo (UC01). */
    private void novaVenda() {
        JTextField cliente = TemaCaixa.campo(16);
        JComboBox<PoliticaDesconto> desconto = new JComboBox<>(
                facade.listarPoliticasDesconto().toArray(new PoliticaDesconto[0]));
        desconto.setFont(TemaCaixa.fonte(15));
        desconto.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                if (valor instanceof PoliticaDesconto) {
                    PoliticaDesconto politica = (PoliticaDesconto) valor;
                    setText(politica.getCodigo() + "   -   " + politica.getDescricao());
                }
                setBorder(new EmptyBorder(4, 8, 4, 8));
                return this;
            }
        });

        JPanel formulario = TemaCaixa.formulario(new String[] {"Cliente", "Desconto"},
                new JComponent[] {cliente, desconto});
        TemaCaixa.perguntar(this, "Nova venda (F2)", formulario, cliente);

        PoliticaDesconto escolhida = (PoliticaDesconto) desconto.getSelectedItem();
        pedidoAtual = facade.registrarPedido(cliente.getText(), escolhida.getCodigo());
        codigoDoUltimoItem = null;
        mensagem("Pedido #" + pedidoAtual.getNumero() + " aberto para " + pedidoAtual.getCliente()
                + ". Digite os códigos dos produtos.", TipoMensagem.SUCESSO);
    }

    /** Enter no campo de código - inclui o produto no pedido (UC01). */
    private void adicionarItem() {
        String texto = campoCodigo.getText().trim();
        if (texto.isEmpty()) {
            return;
        }
        int quantidade;
        String codigo;
        Matcher vezes = QUANTIDADE_VEZES_CODIGO.matcher(texto);
        if (vezes.matches()) {
            quantidade = Integer.parseInt(vezes.group(1));
            codigo = vezes.group(2);
        } else {
            quantidade = TemaCaixa.paraInteiro(campoQuantidade.getText(), "Qtd");
            codigo = texto;
        }

        if (pedidoAtual != null && pedidoAtual.getStatus() == StatusPedido.CONFIRMADO) {
            throw new RegraDeNegocioException("O pedido #" + pedidoAtual.getNumero()
                    + " já foi confirmado e não aceita itens. Use F5 para receber ou F2 para uma nova venda.");
        }
        if (pedidoAtual == null || pedidoAtual.getStatus() != StatusPedido.ABERTO) {
            novaVenda();   // primeiro produto de um cliente novo: abre a venda antes
        }

        pedidoAtual = facade.adicionarItem(pedidoAtual.getNumero(), codigo, quantidade);
        codigoDoUltimoItem = codigo.trim().toUpperCase();
        campoCodigo.setText("");
        campoQuantidade.setText("1");
        ItemPedido item = itemDoPedido(codigoDoUltimoItem);
        mensagem("Item incluído: " + quantidade + " x " + (item == null ? codigoDoUltimoItem : item.getNomeProduto())
                + ".", TipoMensagem.SUCESSO);
    }

    /** F4 - ABERTO para CONFIRMADO: reserva o estoque e gera a cobrança (UC02). */
    private void confirmar() {
        Pedido pedido = exigirPedido();
        boolean confirmouAgora = facade.confirmarPedido(pedido.getNumero());
        if (confirmouAgora) {
            complementarMensagem("Estoque reservado e cobrança gerada. F5 para receber.");
        } else {
            mensagem("O pedido #" + pedido.getNumero() + " já estava confirmado. Nada foi alterado "
                    + "(nenhuma reserva nem cobrança nova).", TipoMensagem.INFO);
        }
    }

    /** F5 - recebe o pagamento e finaliza (baixa o estoque e a cobrança fica PAGA). */
    private void receber() {
        Pedido pedido = exigirPedido();
        if (pedido.getStatus() != StatusPedido.CONFIRMADO) {
            String dica = pedido.getStatus() == StatusPedido.ABERTO ? " Pressione F4 para confirmar antes." : "";
            throw new RegraDeNegocioException("Só é possível receber um pedido CONFIRMADO. O pedido #"
                    + pedido.getNumero() + " está " + pedido.getStatus() + "." + dica);
        }
        long total = pedido.getTotal().getCentavos();

        JTextField recebido = TemaCaixa.campo(22);
        recebido.setText(TemaCaixa.paraTextoDeValor(total));
        JLabel troco = TemaCaixa.rotulo(" ", TemaCaixa.fonteNegrito(20), TemaCaixa.VERDE);
        atualizarTroco(troco, recebido.getText(), total);
        TemaCaixa.aoDigitar(recebido, () -> atualizarTroco(troco, recebido.getText(), total));

        JPanel conteudo = new JPanel(new BorderLayout(0, 12));
        conteudo.add(TemaCaixa.rotulo("Pedido #" + pedido.getNumero() + "  -  " + pedido.getCliente(),
                TemaCaixa.fonte(15), TemaCaixa.TEXTO_SUAVE), BorderLayout.NORTH);
        JPanel meio = new JPanel(new BorderLayout(0, 8));
        meio.add(TemaCaixa.rotulo("Total a pagar:  " + pedido.getTotal(), TemaCaixa.fonteNegrito(24),
                TemaCaixa.TEXTO), BorderLayout.NORTH);
        meio.add(TemaCaixa.formulario(new String[] {"Valor recebido (R$)"}, new JComponent[] {recebido}),
                BorderLayout.CENTER);
        conteudo.add(meio, BorderLayout.CENTER);
        conteudo.add(troco, BorderLayout.SOUTH);
        TemaCaixa.perguntar(this, "Receber pagamento (F5)", conteudo, recebido);

        long valorRecebido = TemaCaixa.paraCentavos(recebido.getText());
        if (valorRecebido < total) {
            throw new RegraDeNegocioException("Valor recebido (" + new Dinheiro(valorRecebido)
                    + ") é menor que o total (" + pedido.getTotal() + "). Nada foi alterado.");
        }
        facade.finalizarPedido(pedido.getNumero());
        complementarMensagem("Pagamento recebido. Troco: " + new Dinheiro(valorRecebido - total) + ".");
    }

    private void atualizarTroco(JLabel troco, String texto, long total) {
        try {
            long valor = TemaCaixa.paraCentavos(texto);
            if (valor < total) {
                troco.setForeground(TemaCaixa.VERMELHO);
                troco.setText("Faltam " + new Dinheiro(total - valor));
            } else {
                troco.setForeground(TemaCaixa.VERDE);
                troco.setText("Troco: " + new Dinheiro(valor - total));
            }
        } catch (RegraDeNegocioException e) {
            troco.setForeground(TemaCaixa.TEXTO_SUAVE);
            troco.setText("Digite o valor no formato 120,00");
        }
    }

    /** F8 - cancela o pedido do caixa (UC03). Quem decide se pode é o domínio. */
    private void cancelar() {
        Pedido pedido = exigirPedido();
        StatusPedido status = pedido.getStatus();
        if (status == StatusPedido.ABERTO || status == StatusPedido.CONFIRMADO) {
            String efeito = status == StatusPedido.CONFIRMADO
                    ? "A reserva de estoque será devolvida e a cobrança será cancelada."
                    : "Nenhum estoque foi reservado ainda.";
            int resposta = JOptionPane.showConfirmDialog(this,
                    "Cancelar o pedido #" + pedido.getNumero() + " de " + pedido.getCliente() + "?\n" + efeito,
                    "Cancelar pedido (F8)", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (resposta != JOptionPane.YES_OPTION) {
                throw new TemaCaixa.Cancelado();
            }
        }
        facade.cancelarPedido(pedido.getNumero());   // FINALIZADO/CANCELADO: o domínio recusa com a mensagem certa
    }

    /** F3 - consulta de produtos; o código escolhido vai para o campo. */
    private void consultarProdutos() {
        String codigo = new DialogoProdutos(this, facade.listarProdutos()).escolher();
        if (codigo != null) {
            campoCodigo.setText(codigo);
            mensagem("Produto " + codigo + " selecionado. Confira a quantidade e pressione Enter.", TipoMensagem.INFO);
        }
    }

    /** F6 - lista de pedidos; o escolhido é carregado no caixa. */
    private void abrirPedidos() {
        Integer numero = new DialogoPedidos(this, facade.listarPedidos()).escolher();
        if (numero != null) {
            pedidoAtual = facade.buscarPedido(numero);
            codigoDoUltimoItem = null;
            mensagem("Pedido #" + numero + " carregado no caixa (" + pedidoAtual.getStatus() + ").", TipoMensagem.INFO);
        }
    }

    /** F9 - produtos e estoque. A permissão é conferida na camada de serviço (RN06). */
    private void abrirEstoque() {
        facade.verificarAcessoDeGerente("gerenciar produtos e estoque");
        new DialogoEstoque(this, facade).setVisible(true);
    }

    /** F10 - encerra a sessão e volta para a abertura de caixa. */
    private void trocarOperador() {
        facade.sair();
        pedidoAtual = null;
        codigoDoUltimoItem = null;
        mostrarLogin();
    }

    /** Esc - limpa o que foi digitado. */
    private void limparEntrada() {
        campoCodigo.setText("");
        campoQuantidade.setText("1");
        devolverFocoAoCodigo();
    }

    private Pedido exigirPedido() {
        if (pedidoAtual == null) {
            throw new RegraDeNegocioException("Nenhum pedido no caixa. Pressione F2 para uma nova venda "
                    + "ou F6 para abrir um pedido existente.");
        }
        return pedidoAtual;
    }

    // ==================================================================
    // Atualização da tela
    // ==================================================================

    /** Relê tudo pela fachada (o arquivo é a fonte da verdade) e redesenha. */
    private void atualizarTela() {
        produtos = facade.listarProdutos();
        if (pedidoAtual != null) {
            pedidoAtual = facade.buscarPedido(pedidoAtual.getNumero());
        }
        cupom.setRowCount(0);

        if (pedidoAtual == null) {
            tituloPedido.setText("Caixa livre");
            detalhePedido.setText("Digite o código do primeiro produto ou pressione F2 para uma nova venda.");
            TemaCaixa.pintarSelo(seloStatus, "LIVRE");
            ultimoItemNome.setText("-");
            ultimoItemConta.setText(" ");
            valorSubtotal.setText(Dinheiro.ZERO.toString());
            rotuloDesconto.setText("Desconto");
            valorDesconto.setText("- " + Dinheiro.ZERO);
            valorTotal.setText(Dinheiro.ZERO.toString());
            situacaoCobranca.setText(" ");
            botaoConfirmar.setEnabled(false);
            botaoReceber.setEnabled(false);
            botaoCancelar.setEnabled(false);
            atualizarPrevia();
            return;
        }

        List<ItemPedido> itens = pedidoAtual.getItens();
        for (int i = 0; i < itens.size(); i++) {
            ItemPedido item = itens.get(i);
            cupom.addRow(new Object[] {String.format("%03d", i + 1), item.getCodigoProduto(), item.getNomeProduto(),
                    item.getQuantidade(), item.getPrecoUnitario(), item.getSubtotal()});
        }
        if (!itens.isEmpty()) {
            tabelaCupom.scrollRectToVisible(tabelaCupom.getCellRect(itens.size() - 1, 0, true));
        }

        StatusPedido status = pedidoAtual.getStatus();
        tituloPedido.setText("Pedido #" + pedidoAtual.getNumero());
        detalhePedido.setText("Cliente: " + pedidoAtual.getCliente() + "      Atendente: " + pedidoAtual.getLoginAtendente());
        TemaCaixa.pintarSelo(seloStatus, status.name());

        ItemPedido ultimo = codigoDoUltimoItem == null ? null : itemDoPedido(codigoDoUltimoItem);
        if (ultimo == null && !itens.isEmpty()) {
            ultimo = itens.get(itens.size() - 1);
        }
        if (ultimo == null) {
            ultimoItemNome.setText("-");
            ultimoItemConta.setText(" ");
        } else {
            ultimoItemNome.setText(ultimo.getNomeProduto());
            ultimoItemConta.setText(ultimo.getQuantidade() + " x " + ultimo.getPrecoUnitario()
                    + "   =   " + ultimo.getSubtotal());
        }

        valorSubtotal.setText(pedidoAtual.getSubtotal().toString());
        rotuloDesconto.setText(pedidoAtual.getPoliticaDesconto().getDescricao());
        valorDesconto.setText("- " + pedidoAtual.getDesconto());
        valorTotal.setText(pedidoAtual.getTotal().toString());

        Cobranca cobranca = facade.buscarCobrancaDoPedido(pedidoAtual.getNumero());
        situacaoCobranca.setText(cobranca == null
                ? "Cobrança: gerada ao confirmar (F4)"
                : "Cobrança #" + cobranca.getNumero() + ":  " + cobranca.getValor() + "  -  " + cobranca.getStatus());

        botaoConfirmar.setEnabled(status == StatusPedido.ABERTO && !itens.isEmpty());
        botaoReceber.setEnabled(status == StatusPedido.CONFIRMADO);
        botaoCancelar.setEnabled(status == StatusPedido.ABERTO || status == StatusPedido.CONFIRMADO);
        atualizarPrevia();
    }

    /** Mostra nome, preço e disponível do produto enquanto o código é digitado. */
    private void atualizarPrevia() {
        String texto = campoCodigo.getText().trim();
        if (texto.isEmpty()) {
            previa.setForeground(TemaCaixa.TEXTO_SUAVE);
            previa.setText("Dica: 3*P001 inclui 3 unidades      F3 consulta produtos      Esc limpa");
            return;
        }
        Matcher vezes = QUANTIDADE_VEZES_CODIGO.matcher(texto);
        String codigo = (vezes.matches() ? vezes.group(2) : texto).toUpperCase();
        for (Produto produto : produtos) {
            if (produto.getCodigo().equals(codigo)) {
                previa.setForeground(produto.atingiuEstoqueMinimo() ? TemaCaixa.AMBAR : TemaCaixa.VERDE);
                previa.setText(produto.getNome() + "      " + produto.getPreco() + "      "
                        + produto.getEstoqueDisponivel() + " disponível(is)");
                return;
            }
        }
        previa.setForeground(TemaCaixa.TEXTO_SUAVE);
        previa.setText("Nenhum produto com o código " + codigo + ".");
    }

    private ItemPedido itemDoPedido(String codigo) {
        for (ItemPedido item : pedidoAtual.getItens()) {
            if (item.getCodigoProduto().equals(codigo)) {
                return item;
            }
        }
        return null;
    }

    private void mensagem(String texto, TipoMensagem tipo) {
        barraMensagem.setText(texto);
        switch (tipo) {
            case SUCESSO:
                barraMensagem.setBackground(TemaCaixa.VERDE_FUNDO);
                barraMensagem.setForeground(TemaCaixa.VERDE);
                break;
            case ERRO:
                barraMensagem.setBackground(TemaCaixa.VERMELHO_FUNDO);
                barraMensagem.setForeground(TemaCaixa.VERMELHO);
                Toolkit.getDefaultToolkit().beep();
                break;
            default:
                barraMensagem.setBackground(TemaCaixa.AZUL_FUNDO);
                barraMensagem.setForeground(TemaCaixa.AZUL);
        }
    }

    private void complementarMensagem(String texto) {
        barraMensagem.setText(barraMensagem.getText() + "   " + texto);
    }

    // ==================================================================
    // OBSERVER - a CentralDeNotificacoes chama estes métodos
    // ==================================================================

    @Override
    public void statusDoPedidoMudou(Pedido pedido, StatusPedido statusAnterior, StatusPedido statusNovo) {
        mensagem("Pedido #" + pedido.getNumero() + " (" + pedido.getCliente() + ") passou de " + statusAnterior
                + " para " + statusNovo + ".", statusNovo == StatusPedido.CANCELADO ? TipoMensagem.INFO
                : TipoMensagem.SUCESSO);
    }

    @Override
    public void estoqueAtingiuMinimo(Produto produto) {
        alertas.add(produto.getNome() + " (" + produto.getEstoqueDisponivel() + " disp., mínimo "
                + produto.getEstoqueMinimo() + ")");
        barraAlertas.setText("Estoque baixo, avise o gerente:   " + String.join("   |   ", alertas));
        barraAlertas.setVisible(true);
    }
}
