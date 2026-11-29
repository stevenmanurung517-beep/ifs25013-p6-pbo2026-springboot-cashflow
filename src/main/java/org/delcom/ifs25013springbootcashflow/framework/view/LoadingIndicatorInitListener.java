package org.delcom.ifs25013springbootcashflow.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

/**
 * Konfigurasi global: indikator loading serta dasar aksesibilitas dan SEO
 * pada dokumen HTML awal (judul, deskripsi, landmark main, dan heading).
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    private static final String APP_TITLE = "Cashflow";
    private static final String APP_DESCRIPTION =
            "Cashflow adalah aplikasi pencatatan pemasukan dan pengeluaran dengan analisis keuangan berbasis AI.";

    private static final String LANDMARK_SCRIPT = """
            (function () {
              function fix(n) {
                if (n.localName === 'vaadin-connection-indicator') {
                  n.setAttribute('role', 'region');
                  n.setAttribute('aria-label', 'Status koneksi');
                  return true;
                }
                return false;
              }
              var found = false;
              document.querySelectorAll('vaadin-connection-indicator').forEach(function (n) {
                found = fix(n) || found;
              });
              if (found) { return; }
              var observer = new MutationObserver(function (mutations) {
                mutations.forEach(function (m) {
                  m.addedNodes.forEach(function (n) {
                    if (fix(n)) { observer.disconnect(); }
                  });
                });
              });
              observer.observe(document.documentElement, { childList: true, subtree: true });
            })();
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration conf = uiEvent.getUI().getLoadingIndicatorConfiguration();
            conf.setApplyDefaultTheme(true);
            conf.setFirstDelay(150);
            conf.setSecondDelay(600);
            conf.setThirdDelay(1500);
        });

        event.addIndexHtmlRequestListener(response -> {
            Document document = response.getDocument();
            Element head = document.head();
            if (head.getElementsByTag("title").isEmpty()) {
                head.appendElement("title").text(APP_TITLE);
            }
            if (head.select("meta[name=description]").isEmpty()) {
                head.appendElement("meta").attr("name", "description").attr("content", APP_DESCRIPTION);
            }
            head.appendElement("script").appendText(LANDMARK_SCRIPT);

            Element html = document.selectFirst("html");
            if (html != null) {
                html.attr("lang", "id");
            }

            Element outlet = document.getElementById("outlet");
            if (outlet != null && !"main".equals(outlet.parent() == null ? "" : outlet.parent().tagName())) {
                Element main = new Element("main");
                main.attr("style", "height:100%;width:100%");
                outlet.replaceWith(main);
                main.appendElement("h1")
                        .attr("style", "position:absolute;width:1px;height:1px;overflow:hidden;clip:rect(0,0,0,0)")
                        .text(APP_TITLE);
                main.appendChild(outlet);
            }
        });
    }
}