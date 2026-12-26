package com.ibeonennada.nada.user;

import java.util.regex.Pattern;

public final class EmailAddress {
    /** 한 사람의 주소만 받는다. 실제로 받을 수 있는지는 확인하지 않는다. */
    private static final Pattern FORMAT = Pattern.compile("[^\\s@,;:<>()\"]+@[^\\s@,;:<>()\"]+\\.[^\\s@,;:<>()\"]+");

    private EmailAddress() {}

    public static boolean isValid(String email) {
        return email != null && email.length() <= 255 && FORMAT.matcher(email).matches();
    }
}
