package com.bank.util;

/**
 * CLI helper to print BCrypt hashes — used during development to generate seed passwords.
 * Usage: java -cp <classpath> com.bank.util.HashPrinter <password>
 */
public class HashPrinter {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: HashPrinter <password>");
            System.exit(1);
        }
        System.out.println(PasswordUtil.hash(args[0]));
    }
}
