package az.iktex.organization.structure.testders.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public class LanguageLocaleResolver implements org.springframework.web.servlet.LocaleResolver{

    private static final Locale DEFAULT_LOCALE = Locale.of("az");

    @Override
    public Locale resolveLocale(HttpServletRequest request) {

        String language= request.getParameter("lang");
        if(language==null || language.isBlank()){
            language=request.getHeader("Accept-Language");
        }
        return toLocale(language);

    }
    private Locale toLocale(String language){
        if(language==null || language.isBlank()){
            return DEFAULT_LOCALE;
        }

        String lang=language.trim().split("[,;-]",2)[0].toLowerCase().trim();

        switch (lang){
            case "ru","rus":
                return Locale.of("ru");
            case "en","eng":
                return Locale.ENGLISH;
            default:
                return DEFAULT_LOCALE;
        }

    }

    @Override
    public void setLocale(HttpServletRequest request,
                          @Nullable HttpServletResponse response,
                          @Nullable Locale locale) {
        throw new UnsupportedOperationException();

    }
}
