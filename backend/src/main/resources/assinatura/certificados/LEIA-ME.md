# Certificados aceitos na assinatura do termo

Coloque aqui os certificados (`.cer`, `.crt` ou `.pem`) da cadeia da autoridade certificadora
do gov.br: a raiz e as intermediárias. Os autoassinados viram raízes confiáveis; os demais,
intermediários.

Sem nenhum certificado nesta pasta, a API não aceita termos assinados. O formulário e o
endpoint `GET /api/v1/voluntarias/cadastro/config` avisam com `assinaturaConfigurada: false`.

Baixe os certificados só de fonte oficial (gov.br/ITI) e confira as impressões digitais antes
de colocar aqui.
