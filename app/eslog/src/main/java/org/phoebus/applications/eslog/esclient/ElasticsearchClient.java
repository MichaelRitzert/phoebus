package org.phoebus.applications.eslog.esclient;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.function.Function;
import java.util.logging.Logger;

import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonObject;

/**
 * Synchronous client to post a query to an Elasticsearch server.
 *
 * The query is passed in as a {@link JSONObject}. The results are returned one
 * by one to the provided callback function
 * {@link ElasticsearchClient#dataConsumer}.
 *
 * Additionally, the entire response is passed to the
 * {@link ElasticsearchClient#responseConsumer} function, so that all metadata
 * is available to the caller.
 *
 * Scrolling can be used if an unlimited number of results is requested.
 *
 * @author Michael Ritzert
 */
public class ElasticsearchClient
{
    protected static final Logger LOGGER = Logger
            .getLogger(ElasticsearchClient.class.getName());

    /** The name of the field in the query defining the scrolling page size. */
    protected static final String QUERY_PAGE_SIZE_FIELD = "size"; //$NON-NLS-1$
    /**
     * The name of the field in the second and later query containing the scroll
     * id.
     */
    protected static final String QUERY_SCROLL_ID = "scroll_id"; //$NON-NLS-1$
    /**
     * The name of the field in the second and later query containing the scroll
     * settings.
     */
    protected static final String QUERY_SCROLL_PARAMETER = "scroll"; //$NON-NLS-1$
    /**
     * The name of the array within the {@link #RESPONSE_HITS_FIELD} field
     * containing the actual hits.
     */
    protected static final String RESPONSE_HITS_ARRAY = "hits"; //$NON-NLS-1$
    /** The name of the field in the response containing the hit information. */
    protected static final String RESPONSE_HITS_FIELD = "hits"; //$NON-NLS-1$
    /** The field in the response containing the scroll id. */
    protected static final String RESPONSE_SCROLL_ID = "_scroll_id"; //$NON-NLS-1$
    /** The URL to access for the second and later scroll request. */
    protected static final String SCROLL_URL = "/_search/scroll"; //$NON-NLS-1$
    /**
     * The URL parameter to add for the first request to request scrolling mode.
     */
    protected static final String SCROLL_URL_PARAMETER = "?scroll="; //$NON-NLS-1$
    /** The URL part to append for search queries. */
    protected static final String SEARCH_URL = "/_search"; //$NON-NLS-1$

    /**
     * The {@link HttpClient} to use for HTTP(S) requests.
     *
     * If this is {@code null}, the default
     * {@link java.net.http.HttpClient.newHttpClient()} is used.
     */
    protected HttpClient client = null;

    /** The function handling incoming results. */
    protected final Function<JsonObject, Boolean> dataConsumer;

    /** The function receiving the full response. */
    protected Function<JsonObject, Boolean> responseConsumer = null;

    /** The active {@link ScrollSettings}. */
    protected ScrollSettings scrollSettings;

    /** The URL of the Elasticsearch server. */
    protected final String server;

    /**
     * Initialize with the required settings.
     *
     * @param server
     *            The URL of the Elasticsearch REST API.
     * @param dataConsumer
     *            The callback function for results.
     */
    public ElasticsearchClient(String server,
            Function<JsonObject, Boolean> dataConsumer)
    {
        if ((null == server) || server.isEmpty())
        {
            throw new IllegalArgumentException("server is required."); //$NON-NLS-1$
        }
        if (null == dataConsumer)
        {
            throw new IllegalArgumentException("dataConsumer is required."); //$NON-NLS-1$
        }
        this.server = server;
        this.dataConsumer = dataConsumer;
    }

    /**
     * Expire the scroll context on the server.
     *
     * @param scrollId
     *            The context's scroll id. Passing {@code null} will lead to no
     *            action being performed.
     */
    protected void clearScrolling(String scrollId)
    {
        if (null == scrollId)
        {
            return;
        }
        try
        {
            JsonObject clear = Json.createObjectBuilder()
                    .add(QUERY_SCROLL_ID, scrollId).build();
            performQuery(SCROLL_URL, builder -> {
                return builder.method("DELETE", //$NON-NLS-1$
                        BodyPublishers.ofString(clear.toString()));
            });
        }
        catch (Throwable e)
        { // do not bother about errors. nothing we can do about it, anyway.
        }
    }

    /**
     * Execute a query against the Elasticsearch server.
     *
     * If scrolling is used, and a {@code size} field is present in the query,
     * the {@code size} field is discarded.
     *
     * @param index
     *            The index (and optionally the mapping, separated with /) to
     *            query.
     * @param query
     *            The query to perform in <a href=
     *            "https://www.elastic.co/guide/en/elasticsearch/reference/current/query-dsl.html">Query
     *            DSL</a> form.
     * @throws InterruptedException
     * @throws IOException
     * @throws RuntimeException
     */
    public void executeQuery(String index, JsonObject query)
            throws RuntimeException, IOException, InterruptedException
    {
        if ((null == index) || index.isEmpty())
        {
            throw new IllegalArgumentException("index is required."); //$NON-NLS-1$
        }
        if (null == query)
        {
            throw new IllegalArgumentException("query is required."); //$NON-NLS-1$
        }

        // first query
        JsonObject scrollRequest = query;
        // TODO: properly encode all this
        String uri = "/" + index + SEARCH_URL; //$NON-NLS-1$
        if (null != this.scrollSettings)
        {
            if (query.containsKey(QUERY_PAGE_SIZE_FIELD))
            {
                LOGGER.warning(
                        String.format("Removed user-provided '%s' field.", //$NON-NLS-1$
                                QUERY_PAGE_SIZE_FIELD));
            }
            var nextQuery = Json.createObjectBuilder();
            query.forEach(nextQuery::add);
            nextQuery.add(QUERY_PAGE_SIZE_FIELD,
                    this.scrollSettings.getPageSize());
            query = nextQuery.build();
            uri += SCROLL_URL_PARAMETER + this.scrollSettings.getTimeout();
        }

        do
        {
            String body = scrollRequest.toString();
            // perform the HTTP request
            JsonObject result = performQuery(uri, builder -> {
                return builder.POST(BodyPublishers.ofString(body));
            });

            // all following requests go to this URL with the scroll id as
            // returned by handleResponse.
            scrollRequest = handleResponse(result);
            uri = SCROLL_URL;
        }
        while (null != scrollRequest);
    }

    /**
     * Handle the response returned by the Elasticsearch server.
     *
     * This method takes care of distributing the returned hits to the callback
     * function, and determines whether another query in scrolling mode needs to
     * be performed.
     *
     * @param result
     *            The response received from the server.
     * @return If != null, use this String to perform the next query.
     * @throws JSONException
     */
    protected JsonObject handleResponse(JsonObject result)
    {
        // default: no scrolling ⇒ no next request
        JsonObject ret = null;
        String scrollId = null;
        // if we use scrolling, a _scroll_id is present and this has to be
        // passed in the next request.
        if (result.containsKey(RESPONSE_SCROLL_ID))
        {
            if (null == this.scrollSettings)
            {
                // weird things going on.
                throw new RuntimeException(
                        "Scrolling result received, but scrolling not configured."); //$NON-NLS-1$
            }
            scrollId = result.getString(RESPONSE_SCROLL_ID);
            ret = Json.createObjectBuilder()
                    .add(QUERY_SCROLL_PARAMETER,
                            this.scrollSettings.getTimeout())
                    .add(QUERY_SCROLL_ID, scrollId).build();
        }

        synchronized (this)
        {
            if (null != this.responseConsumer)
            {
                Boolean goOn = this.responseConsumer.apply(result);
                if ((null == goOn) || !goOn)
                {
                    // abort the query, if false is returned.
                    // (also guard against a null return.)
                    clearScrolling(scrollId);
                    return null;
                }
            }
        }

        final JsonArray array = result.getJsonObject(RESPONSE_HITS_FIELD)
                .getJsonArray(RESPONSE_HITS_ARRAY);
        final int count = array.size();
        if (0 == count)
        {
            // from the documentation
            // https://www.elastic.co/guide/en/elasticsearch/reference/current/search-request-scroll.html:
            // "The size parameter allows you to
            // configure the maximum number of hits to be returned with each
            // batch of results. Each call to the scroll API returns the next
            // batch of results until there are no more results left to return,
            // ie the hits array is empty."
            // ⇒ no results = we're done
            clearScrolling(scrollId);
            return null;
        }
        for (int i = 0; i < count; ++i)
        {
            JsonObject msg = array.getJsonObject(i);
            Boolean cont = this.dataConsumer.apply(msg);
            if ((null == cont) || (!cont))
            {
                // the user returning false signals to end the processing.
                clearScrolling(scrollId);
                return null;
            }
        }

        return ret;
    }

    /**
     * Perform an HTTP query.
     *
     * @param uri
     *            The URI on the configured server.
     * @param method
     *            The method to call on the WebResource.Builder.
     * @return The JSON data returned by Elasticsearch.
     * @throws RuntimeException
     * @throws InterruptedException
     * @throws IOException
     */
    JsonObject performQuery(String uri,
            Function<HttpRequest.Builder, HttpRequest.Builder> method)
            throws RuntimeException, IOException, InterruptedException
    {
        // check, if the user configured a special client.
        HttpClient c = null;
        synchronized (this)
        {
            c = (null != this.client) ? this.client
                    : HttpClient.newHttpClient();
        }

        // perform the HTTP request
        var builder = HttpRequest.newBuilder()
                .uri(URI.create(this.server + uri))
                .header("Content-Type", "application/json"); //$NON-NLS-1$//$NON-NLS-2$
        var request = method.apply(builder).build();
        var response = c.send(request, BodyHandlers.ofInputStream());
        if (200 != response.statusCode())
        {
            try (var body = response.body())
            {
                LOGGER.warning(body.toString());
            }
            throw new RuntimeException(response.toString());
        }
        try (var body = response.body();
                var reader = Json.createReader(new InputStreamReader(body)))
        {
            return reader.readObject();
        }
    }

    /**
     * Set the {@link HttpClient} to use for HTTP(S) requests to the server.
     *
     * Use this method if the default {@link HttpClient} configuration is not
     * suitable, e.g. because a proxy needs to be used, or an HTTP/2 connection
     * can be shared.
     *
     * This class does not take ownership.
     *
     * @param client
     *            The {@link HttpClient} to use. {@code null} to revert to the
     *            default {@code Client.create()}.
     */
    public void setClient(HttpClient client)
    {
        synchronized (this)
        {
            this.client = client;
        }
    }

    /**
     * Set the function to call with the entire result.
     *
     * Within this function, all metadata of the response can be accessed. This
     * function is called (once for each chunk of scrolling data) before any
     * calls to the {@link ElasticsearchClient#dataConsumer} function receiving
     * the individual hits of this result set. If {@code false} is returned by
     * the function, further processing of the result set is immediately
     * terminated.
     *
     * Set to {@code null} to disable the functionality.
     *
     * @param responseConsumer
     *            The function to set.
     */
    public void setResponseConsumer(
            Function<JsonObject, Boolean> responseConsumer)
    {
        synchronized (this)
        {
            this.responseConsumer = responseConsumer;
        }
    }

    /**
     * Configure scrolling.
     *
     * The default setting is scrolling disabled.
     *
     * @param scrollSettings
     *            The scroll settings to use. Set {@code null} to deactivate
     *            scrolling.
     */
    public void setScrollSettings(ScrollSettings scrollSettings)
    {
        this.scrollSettings = scrollSettings;
    }
}
