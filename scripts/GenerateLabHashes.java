import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

// Synthetic teaching passwords only. Never supply a real password on the command line.
class GenerateLabHashes {
    public static void main(String[] args) {
        var encoder = new BCryptPasswordEncoder(10);
        System.out.println("user=" + encoder.encode("user123"));
        System.out.println("admin=" + encoder.encode("admin123"));
        System.out.println("user_again=" + encoder.encode("user123"));
    }
}
