@param String csrfParameterName = null
@param String csrfToken = null

@if(csrfParameterName != null && csrfToken != null)
    <input type="hidden" name="${csrfParameterName}" value="${csrfToken}">
@endif
