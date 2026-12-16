# KalendarzAdwentowy 2.0 (Paper 1.21.x, Java 21)

## Budowanie
    mvn clean package
Gotowy plik: target/KalendarzAdwentowy.jar -> wrzuć do plugins/.
(Jeśli masz stary KalendarzAdwentowy.jar - usuń go i folder plugins/KalendarzAdwentowy.)

## Komendy
/kalendarz [normal|premium]  (alias /adwent)
/kalendarzadmin (alias /kadmin) - panel GUI, perm: kalendarz.admin
  reload | edit <typ> <dzień> | addcmd <typ> <dzień> <komenda> | clearcmds <typ> <dzień>
  give <gracz> <dzień> [typ] | reset <gracz> [dzień|all] [typ] | premium <gracz> <give|remove>
  simday <dzień|off> | player <nick> | stats

## Zaległe nagrody
catch-up: true -> 18 grudnia odbierasz dni 1-18. Start liczony z start-date w config.yml.

## CustomModelData
config.yml -> items.<stan>: material + custom-model-data (+ item-model / texture głowy).
Stany: collected, ready, locked, missed. Na 1.21.4+ resource pack musi mapować custom_model_data
(range_dispatch) albo użyj item-model.
