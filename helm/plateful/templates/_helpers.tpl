{{- define "plateful.labels" -}}
app.kubernetes.io/part-of: plateful
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end -}}
