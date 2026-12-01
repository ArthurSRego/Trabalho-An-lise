package br.ufpb.mercadinho.controlador;

import br.ufpb.mercadinho.dominio.pedido.Pedido;
import br.ufpb.mercadinho.dominio.Produto;
import br.ufpb.mercadinho.dominio.pedido.StatusPedido;
import br.ufpb.mercadinho.dominio.usuario.Usuario;
import br.ufpb.mercadinho.excecao.PersistenciaException;
import br.ufpb.mercadinho.excecao.RegraDeNegocioException;
import br.ufpb.mercadinho.servico.MercadinhoFacade;
import br.ufpb.mercadinho.visao.ConsoleView;
import br.ufpb.mercadinho.excecao.FimDaEntradaException;

public class MercadinhoController {

    private final MercadinhoFacade facade;
    private final ConsoleView view;

    public MercadinhoController(MercadinhoFacade facade, ConsoleView view) {
        this.facade = facade;
        this.view = view;
    }

    /** Laço principal do programa: login -> menu -> login -> ... até digitar SAIR. */
    public void iniciar() {
        view.mostrarTitulo("MERCADINHO BOM JESUS - Sistema de Pedidos");
        try {
            while (fazerLogin()) {
                executarMenu();
            }
        } catch (FimDaEntradaException e) {
            view.mostrar("(fim da entrada de dados)");
        }
        view.mostrar("Até logo!");
    }

    /** @return true se alguém entrou; false se o usuário pediu para fechar o programa. */
    private boolean fazerLogin() {
        while (true) {
            view.mostrarUsuariosDisponiveis(facade.listarUsuarios());
            String login = view.lerTexto("Login (ou SAIR para fechar o programa): ");
            if (login.equalsIgnoreCase("sair")) {
                return false;
            }
            try {
                Usuario usuario = facade.entrar(login);
                view.mostrarSucesso("Bem-vindo(a), " + usuario.getNome() + "! Perfil: " + usuario.getPerfil() + ".");
                return true;
            } catch (RegraDeNegocioException e) {
                view.mostrarErro(e.getMessage());
            }
        }
    }

    private void executarMenu() {
        boolean continuarNoMenu = true;
        while (continuarNoMenu) {
            view.mostrarMenu(facade.getUsuarioLogado());
            int opcao = view.lerInteiro("Escolha uma opção: ");
            try {
                continuarNoMenu = executarOpcao(opcao);
            } catch (RegraDeNegocioException e) {
                // Erro esperado: regra violada, acesso negado, registro inexistente...
                view.mostrarErro(e.getMessage());
            } catch (PersistenciaException e) {
                // Erro técnico no arquivo de dados: mostra a mensagem e a causa original.
                view.mostrarErro(e.getMessage());
                if (e.getCause() != null) {
                    view.mostrarErro("Causa técnica: " + e.getCause());
                }
            }
        }
    }

    /** @return false quando o usuário escolhe sair do menu (logout). */
    private boolean executarOpcao(int opcao) {
        switch (opcao) {
            case 1:
                registrarPedido();
                break;
            case 2:
                incluirItensEmPedidoExistente();
                break;
            case 3:
                confirmarPedido();
                break;
            case 4:
                finalizarPedido();
                break;
            case 5:
                cancelarPedido();
                break;
            case 6:
                view.mostrarPedidos(facade.listarPedidos());
                break;
            case 7:
                verPedido();
                break;
            case 8:
                view.mostrarProdutos(facade.listarProdutos());
                break;
            case 9:
                cadastrarProduto();
                break;
            case 10:
                alterarPreco();
                break;
            case 11:
                registrarEntrada();
                break;
            case 12:
                registrarSaida();
                break;
            case 13:
                view.mostrarProdutos(facade.listarProdutosParaRepor());
                break;
            case 0:
                facade.sair();
                view.mostrar("Sessão encerrada.");
                return false;
            default:
                view.mostrarErro("Opção inválida: " + opcao + ".");
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Pedidos
    // ------------------------------------------------------------------

    /** UC01 - Registrar pedido: cliente + política de desconto + itens. */
    private void registrarPedido() {
        String cliente = view.lerTextoObrigatorio("Nome do cliente: ");
        view.mostrarPoliticas(facade.listarPoliticasDesconto());
        String codigoPolitica = view.lerTextoObrigatorio("Código da política de desconto: ");
        Pedido pedido = facade.registrarPedido(cliente, codigoPolitica);
        view.mostrarSucesso("Pedido #" + pedido.getNumero() + " registrado para " + pedido.getCliente()
                + " (status " + pedido.getStatus() + ").");
        incluirItens(pedido.getNumero());
    }

    /** UC01 - continuar incluindo itens em um pedido ABERTO já registrado. */
    private void incluirItensEmPedidoExistente() {
        int numero = view.lerInteiro("Número do pedido: ");
        facade.buscarPedido(numero);   // se o pedido não existir, a fachada lança exceção com a mensagem
        incluirItens(numero);
    }

    private void incluirItens(int numeroPedido) {
        view.mostrarProdutos(facade.listarProdutos());
        view.mostrar("Inclua os itens do pedido #" + numeroPedido + ". Deixe o código vazio para terminar.");
        while (true) {
            String codigo = view.lerTexto("Código do produto: ");
            if (codigo.isEmpty()) {
                break;
            }
            int quantidade = view.lerInteiro("Quantidade: ");
            try {
                Pedido pedido = facade.adicionarItem(numeroPedido, codigo, quantidade);
                view.mostrarSucesso("Item incluído. Total do pedido até agora: " + pedido.getTotal());
            } catch (RegraDeNegocioException e) {
                // Ex.: estoque insuficiente. Mostra o motivo e continua pedindo itens.
                view.mostrarErro(e.getMessage());
            }
        }
        view.mostrarPedido(facade.buscarPedido(numeroPedido), facade.buscarCobrancaDoPedido(numeroPedido));
    }

    /** UC02 - Confirmar pedido. */
    private void confirmarPedido() {
        int numero = view.lerInteiro("Número do pedido a confirmar: ");
        boolean confirmouAgora = facade.confirmarPedido(numero);
        if (confirmouAgora) {
            view.mostrarSucesso("Pedido #" + numero + " confirmado: estoque reservado e cobrança gerada.");
        } else {
            // RN03: a repetição do comando não tem efeito.
            view.mostrarAviso("O pedido #" + numero + " já estava confirmado. Nada foi alterado "
                    + "(nenhuma reserva nem cobrança nova).");
        }
        view.mostrarPedido(facade.buscarPedido(numero), facade.buscarCobrancaDoPedido(numero));
    }

    /** Finalizar (entrega): baixa o estoque reservado e marca a cobrança como paga. */
    private void finalizarPedido() {
        int numero = view.lerInteiro("Número do pedido a finalizar (entregue ao cliente): ");
        facade.finalizarPedido(numero);
        view.mostrarSucesso("Pedido #" + numero + " finalizado: estoque baixado e cobrança paga.");
        view.mostrarPedido(facade.buscarPedido(numero), facade.buscarCobrancaDoPedido(numero));
    }

    /** UC03 - Cancelar pedido. */
    private void cancelarPedido() {
        int numero = view.lerInteiro("Número do pedido a cancelar: ");
        StatusPedido statusAnterior = facade.cancelarPedido(numero);
        view.mostrarSucesso("Pedido #" + numero + " cancelado (estava " + statusAnterior + ").");
        view.mostrarPedido(facade.buscarPedido(numero), facade.buscarCobrancaDoPedido(numero));
    }

    private void verPedido() {
        int numero = view.lerInteiro("Número do pedido: ");
        view.mostrarPedido(facade.buscarPedido(numero), facade.buscarCobrancaDoPedido(numero));
    }

    // ------------------------------------------------------------------
    // Produtos e estoque (UC04 - somente GERENTE)
    // ------------------------------------------------------------------

    private void cadastrarProduto() {
        facade.verificarAcessoDeGerente("cadastrar produtos");   // avisa logo, antes de pedir os dados
        String codigo = view.lerTextoObrigatorio("Código (letras e números, ex.: P010): ");
        String nome = view.lerTextoObrigatorio("Nome: ");
        long preco = view.lerValorEmCentavos("Preço (ex.: 12,50): ");
        int estoqueInicial = view.lerInteiro("Estoque inicial: ");
        int estoqueMinimo = view.lerInteiro("Estoque mínimo (para o alerta de reposição): ");
        Produto produto = facade.cadastrarProduto(codigo, nome, preco, estoqueInicial, estoqueMinimo);
        view.mostrarSucesso("Produto " + produto + " cadastrado.");
    }

    private void alterarPreco() {
        facade.verificarAcessoDeGerente("alterar preços");
        String codigo = view.lerTextoObrigatorio("Código do produto: ");
        long novoPreco = view.lerValorEmCentavos("Novo preço (ex.: 12,50): ");
        Produto produto = facade.alterarPreco(codigo, novoPreco);
        view.mostrarSucesso("Novo preço de " + produto + ": " + produto.getPreco() + ".");
    }

    private void registrarEntrada() {
        facade.verificarAcessoDeGerente("registrar entrada de estoque");
        String codigo = view.lerTextoObrigatorio("Código do produto: ");
        int quantidade = view.lerInteiro("Quantidade que chegou: ");
        Produto produto = facade.registrarEntradaDeEstoque(codigo, quantidade);
        view.mostrarSucesso("Entrada registrada. " + produto + " agora tem " + produto.getEstoqueFisico()
                + " no estoque físico.");
    }

    private void registrarSaida() {
        facade.verificarAcessoDeGerente("registrar saída de estoque");
        String codigo = view.lerTextoObrigatorio("Código do produto: ");
        int quantidade = view.lerInteiro("Quantidade perdida/retirada: ");
        Produto produto = facade.registrarSaidaDeEstoque(codigo, quantidade);
        view.mostrarSucesso("Saída registrada. " + produto + " agora tem " + produto.getEstoqueFisico()
                + " no estoque físico.");
    }
}
