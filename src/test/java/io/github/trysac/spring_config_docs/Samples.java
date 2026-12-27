package io.github.trysac.spring_config_docs;

/** Shared test data. */
final class Samples {
  static final String METADATA =
      """
      {"groups":[{"name":"app.mail","type":"demo.MailProperties"}],
       "properties":[
        {"name":"app.mail.port","type":"java.lang.Integer","description":"Port | number.","defaultValue":25},
        {"name":"app.mail.host","type":"java.lang.String","description":"Host."},
        {"name":"app.mail.timeout","type":"java.time.Duration","defaultValue":"5s"},
        {"name":"app.mail.to","type":"java.util.List<java.lang.String>"},
        {"name":"app.mail.headers","type":"java.util.Map<java.lang.String,java.lang.String>"},
        {"name":"app.mail.attrs","type":"java.util.Map"},
        {"name":"app.mail.mode","type":"java.lang.String"},
        {"name":"app.mail.ratio","type":"java.lang.Double"},
        {"name":"app.mail.enabled","type":"boolean"},
        {"name":"app.mail.ids","type":"java.lang.Long[]"},
        {"name":"app.mail.old","type":"java.lang.String",
         "deprecation":{"reason":"Unused.","replacement":"app.mail.host"}},
        {"name":"top","type":"java.lang.String"},
        {"name":"other.group.value"}],
       "hints":[{"name":"app.mail.mode","values":[{"value":"plain"},{"value":"html","description":"HTML"}]},
        {"name":"app.mail.to","values":[{"value":"a"}]},
        {"name":"app.mail.headers","values":[{"value":"v"}]},
        {"name":"app.mail.headers.keys","values":[{"value":"k"}]}]}
      """;

  private Samples() {}
}
