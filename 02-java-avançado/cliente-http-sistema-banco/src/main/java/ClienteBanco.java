import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.StringJoiner;

public class ClienteBanco {

    private static final String API = "https://sistema-banco-api.onrender.com";

    public static void main(String[] args) {
        System.out.println("API no Render. Após inatividade, a primeira chamada pode levar cerca de 1 minuto.");

        try (var teclado = new Scanner(System.in);
             var cliente = HttpClient.newHttpClient()) {

            while (true) {
                System.out.println("""

                        SISTEMA DE BANCO
                        1 - Verificar disponibilidade da API
                        2 - Cadastrar conta fictícia
                        3 - Consultar minha conta
                        4 - Atualizar meus dados cadastrais
                        5 - Alterar minha senha
                        6 - Consultar meu extrato
                        7 - Depositar saldo fictício
                        8 - Sacar
                        9 - Transferir
                        10 - Encerrar minha conta
                        0 - Sair
                        """);

                try {
                    switch (ler(teclado, "Opção").strip()) {
                        case "1" -> enviar(cliente, "GET", "/actuator/health", null, null);
                        case "2" -> cadastrar(teclado, cliente);
                        case "3" -> enviar(cliente, "GET", "/contas/me", autenticar(teclado), null);
                        case "4" -> atualizarCadastro(teclado, cliente);
                        case "5" -> alterarSenha(teclado, cliente);
                        case "6" -> enviar(cliente, "GET", "/contas/me/extrato?pagina=0&tamanho=20",
                                autenticar(teclado), null);
                        case "7" -> depositar(teclado, cliente);
                        case "8" -> sacar(teclado, cliente);
                        case "9" -> transferir(teclado, cliente);
                        case "10" -> encerrarConta(teclado, cliente);
                        case "0" -> {
                            return;
                        }
                        default -> System.out.println("Opção inválida.");
                    }
                } catch (IllegalArgumentException e) {
                    System.out.println(e.getMessage());
                } catch (IOException e) {
                    System.out.println("Falha na comunicação com a API: " + e.getMessage());
                    System.out.println("Se estava movimentando saldo, consulte o extrato antes de tentar novamente.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nEntrada encerrada.");
        }
    }

    private static void cadastrar(Scanner teclado, HttpClient cliente)
            throws IOException, InterruptedException {
        String titular = ler(teclado, "Nome fictício");
        String cpf = ler(teclado, "CPF fictício válido, somente dígitos").strip();
        String email = ler(teclado, "E-mail fictício (ex. cliente@example.com)").strip();
        String cep = ler(teclado, "CEP válido (ex. 06020-190)").strip();
        String senha = ler(teclado, "Senha exclusiva para a demo (8 a 64 caracteres)");

        String corpo = """
                {
                  "titular": %s,
                  "cpf": %s,
                  "email": %s,
                  "cep": %s,
                  "tipo": "CORRENTE",
                  "saldoInicial": 0,
                  "senha": %s
                }
                """.formatted(json(titular), json(cpf), json(email), json(cep), json(senha));

        enviar(cliente, "POST", "/contas", null, corpo);
    }

    private static void atualizarCadastro(Scanner teclado, HttpClient cliente)
            throws IOException, InterruptedException {
        String autorizacao = autenticar(teclado);
        System.out.println("Deixe em branco os campos que deseja manter.");
        String titular = ler(teclado, "Novo nome fictício").strip();
        String email = ler(teclado, "Novo e-mail fictício").strip();
        String cep = ler(teclado, "Novo CEP (ex. 06020-190)").strip();

        if (titular.isEmpty() && email.isEmpty() && cep.isEmpty()) {
            throw new IllegalArgumentException("Informe pelo menos um campo cadastral.");
        }

        var campos = new StringJoiner(", ", "{", "}");
        if (!titular.isEmpty()) {
            campos.add("\"titular\": " + json(titular));
        }
        if (!email.isEmpty()) {
            campos.add("\"email\": " + json(email));
        }
        if (!cep.isEmpty()) {
            campos.add("\"cep\": " + json(cep));
        }

        if (enviar(cliente, "PATCH", "/contas/me", autorizacao, campos.toString()) == 204) {
            System.out.println("Dados cadastrais atualizados.");
        }
    }

    private static void alterarSenha(Scanner teclado, HttpClient cliente)
            throws IOException, InterruptedException {
        String cpf = ler(teclado, "CPF da conta").strip();
        String senhaAtual = ler(teclado, "Senha atual da conta");
        String novaSenha = ler(teclado, "Nova senha da demo (8 a 64 caracteres, até 72 bytes em UTF-8)");

        String corpo = """
                {"senhaAtual": %s, "novaSenha": %s}
                """.formatted(json(senhaAtual), json(novaSenha));

        if (enviar(cliente, "PATCH", "/contas/me/senha", basic(cpf, senhaAtual), corpo) == 204) {
            System.out.println("Senha alterada. Use a nova senha nas próximas operações.");
        }
    }

    private static void encerrarConta(Scanner teclado, HttpClient cliente)
            throws IOException, InterruptedException {
        String cpf = ler(teclado, "CPF da conta").strip();
        System.out.println("O encerramento exige saldo zero e revoga o acesso à conta.");
        if (!ler(teclado, "Digite SIM para encerrar a conta").strip().equalsIgnoreCase("SIM")) {
            System.out.println("Encerramento cancelado.");
            return;
        }

        String senhaAtual = ler(teclado, "Confirme a senha atual da conta");
        String corpo = """
                {"senhaAtual": %s}
                """.formatted(json(senhaAtual));

        if (enviar(cliente, "DELETE", "/contas/me", basic(cpf, senhaAtual), corpo) == 204) {
            System.out.println("Conta encerrada.");
        }
    }

    private static void depositar(Scanner teclado, HttpClient cliente)
            throws IOException, InterruptedException {
        String autorizacao = autenticar(teclado);
        String valor = lerValor(teclado);
        String corpo = """
                {"valor": %s}
                """.formatted(valor);

        enviar(cliente, "POST", "/contas/me/depositos", autorizacao, corpo);
    }

    private static void sacar(Scanner teclado, HttpClient cliente)
            throws IOException, InterruptedException {
        String cpf = ler(teclado, "CPF da conta").strip();
        String senha = ler(teclado, "Senha atual da conta");
        String valor = lerValor(teclado);

        String corpo = """
                {"valor": %s, "senha": %s}
                """.formatted(valor, json(senha));

        enviar(cliente, "POST", "/contas/me/saques", basic(cpf, senha), corpo);
    }

    private static void transferir(Scanner teclado, HttpClient cliente)
            throws IOException, InterruptedException {
        String cpf = ler(teclado, "CPF da conta de origem").strip();
        String senha = ler(teclado, "Senha atual da conta de origem");
        String destino = ler(teclado, "CPF da conta de destino").strip();
        String valor = lerValor(teclado);

        String corpo = """
                {"cpfDestino": %s, "valor": %s, "senha": %s}
                """.formatted(json(destino), valor, json(senha));

        enviar(cliente, "POST", "/transferencias", basic(cpf, senha), corpo);
    }

    private static String lerValor(Scanner teclado) {
        String entrada = ler(teclado, "Valor em reais (ex. 10,50)")
                .strip()
                .replace(',', '.');

        if (!entrada.matches("[0-9]{1,13}(?:\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Digite um valor positivo com até duas casas decimais.");
        }

        BigDecimal valor = new BigDecimal(entrada);
        if (valor.signum() <= 0) {
            throw new IllegalArgumentException("O valor precisa ser maior que zero.");
        }

        return valor.toPlainString();
    }

    private static int enviar(HttpClient cliente, String metodo, String caminho, String autorizacao, String corpo)
            throws IOException, InterruptedException {
        var requisicao = HttpRequest.newBuilder(URI.create(API + caminho))
                .timeout(Duration.ofSeconds(120))
                .header("Accept", "application/json");

        if (autorizacao != null) {
            requisicao.header("Authorization", autorizacao);
        }

        if (corpo != null) {
            requisicao.header("Content-Type", "application/json");
        }

        requisicao.method(metodo, corpo == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corpo));
        var resposta = cliente.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());

        System.out.println("HTTP " + resposta.statusCode());
        if (!resposta.body().isEmpty()) {
            System.out.println(resposta.body());
        }
        return resposta.statusCode();
    }

    private static String autenticar(Scanner teclado) {
        String cpf = ler(teclado, "CPF da conta").strip();
        String senha = ler(teclado, "Senha da demo");
        return basic(cpf, senha);
    }

    private static String basic(String cpf, String senha) {
        byte[] credenciais = (cpf + ":" + senha).getBytes(StandardCharsets.UTF_8);
        return "Basic " + Base64.getEncoder().encodeToString(credenciais);
    }

    private static String ler(Scanner teclado, String mensagem) {
        System.out.print(mensagem + ": ");
        return teclado.nextLine();
    }

    private static String json(String texto) {
        if (texto.chars().anyMatch(c -> c < 32)) {
            throw new IllegalArgumentException("Remova os caracteres de controle da entrada.");
        }
        return "\"" + texto.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
