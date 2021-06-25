package org.phoebus.applications.eslog.esclient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Logger;

import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonArrayBuilder;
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
 * Point-in-time (PIT) logic is used for large queries. See
 * {@link https://www.elastic.co/guide/en/elasticsearch/reference/current/point-in-time-api.html}
 * for details.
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
     * The name of the array in the second and later query containing the pit
     * information.
     */
    protected static final String QUERY_PIT_OBJECT = "pit"; //$NON-NLS-1$
    /**
     * The name of the field in the second and later query containing the pit
     * id.
     */
    protected static final String QUERY_PIT_ID = "id"; //$NON-NLS-1$
    /**
     * The name of the array within the {@link #RESPONSE_HITS_OBJECT} field
     * containing the actual hits.
     */
    protected static final String RESPONSE_HITS_ARRAY = "hits"; //$NON-NLS-1$
    /** The name of the field in the response containing the hit information. */
    protected static final String RESPONSE_HITS_OBJECT = "hits"; //$NON-NLS-1$
    /** The field in the response containing the pit id. */
    protected static final String RESPONSE_PIT_ID = "pit_id"; //$NON-NLS-1$
    /** The URL to access to create the point-in-time. */
    protected static final String PIT_URL = "/_pit"; //$NON-NLS-1$
    /** The pit field in the initial _pit query response. */
    protected static final String PIT_PIT_ID = "id"; //$NON-NLS-1$
    /** The keep-alive URI parameter. */
    protected static final String PIT_TIMEOUT_PARAMETER = "?keep_alive="; //$NON-NLS-1$
    /** The keep-alive JSON field name. */
    protected static final String PIT_TIMEOUT_FIELD = "keep_alive"; //$NON-NLS-1$
    /** The URL part to append for search queries. */
    protected static final String SEARCH_URL = "/_search"; //$NON-NLS-1$

    /** The name of the PIT search_after field.*/
    protected static final String SEARCH_AFTER = "search_after"; //$NON-NLS-1$
    /** The name of the sort field. */
    protected static final String SORT = "sort"; //$NON-NLS-1$
    /** The name of the track_total_hits setting field. */
    protected static final String TRACK_TOTAL_HITS = "track_total_hits"; //$NON-NLS-1$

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
     * @param pitId
     *            The context's point-in-time id. Passing {@code null} will lead to no
     *            action being performed.
     */
    protected void clearScrolling(String pitId)
    {
        if (null == pitId )
        {
            return;
        }
        try
        {
            JsonObject clear = Json.createObjectBuilder()
                    .add(QUERY_PIT_ID, pitId).build();
            performQuery(PIT_URL, builder -> {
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

        Optional<String> pit_id = Optional.empty();
        
        if (null != this.scrollSettings) {
	        // first query: get the PIT ID
	        // TODO: properly encode all this
	        String uri = "/" + index + PIT_URL; //$NON-NLS-1$
	        uri += PIT_TIMEOUT_PARAMETER + this.scrollSettings.getTimeout();
	        var pit = performQuery(uri, builder -> { return builder.POST(BodyPublishers.noBody()); });
	        pit_id = Optional.of(pit.getString(PIT_PIT_ID));
        }

    	JsonArrayBuilder search_after = null;
        do
        {
            var nextQuery = Json.createObjectBuilder();
            query.forEach(nextQuery::add);
            if (null != this.scrollSettings)
            {
                if (query.containsKey(QUERY_PAGE_SIZE_FIELD))
                {
                    LOGGER.warning(
                            String.format("Removed user-provided '%s' field.", //$NON-NLS-1$
                                    QUERY_PAGE_SIZE_FIELD));
                }
                nextQuery.add(QUERY_PAGE_SIZE_FIELD,
                        this.scrollSettings.getPageSize());
            }
            if (pit_id.isPresent()) {
	            nextQuery.add(QUERY_PIT_OBJECT, Json.createObjectBuilder()
                        .add(QUERY_PIT_ID, pit_id.get())
                        .add(PIT_TIMEOUT_FIELD, this.scrollSettings.getTimeout())
                        );
            }
            if (null != search_after) {
                nextQuery.add(SEARCH_AFTER, search_after);
                nextQuery.add(TRACK_TOTAL_HITS, false);
            }
            final var body = nextQuery.build().toString();
            // perform the HTTP request
            // strictly speaking, the documentation says this is a "GET"
            // request, but GET with body feels strange and POST works fine.
            final var result = performQuery(SEARCH_URL, builder -> {
                return builder.POST(BodyPublishers.ofString(body));
            });
            // refresh!
            if (pit_id.isPresent()) {
                pit_id = Optional.of(result.getString(RESPONSE_PIT_ID));
            }
            search_after = handleResponse(result);
        } while ((null != this.scrollSettings) && (null != search_after));
        pit_id.ifPresent(this::clearScrolling);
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
     * @return "search_after" value to use in the next query.
     * @throws JSONException
     */
    protected JsonArrayBuilder handleResponse(JsonObject result)
    {
        synchronized (this)
        {
            if (null != this.responseConsumer)
            {
                Boolean goOn = this.responseConsumer.apply(result);
                if ((null == goOn) || !goOn)
                {
                    // abort the query, if false is returned.
                    // (also guard against a null return.)
                    return null;
                }
            }
        }

        final JsonArray array = result.getJsonObject(RESPONSE_HITS_OBJECT)
                .getJsonArray(RESPONSE_HITS_ARRAY);
        final int count = array.size();
        if (0 == count)
        {
        	// a query that returns no data ⇒ no further queries
            return null;
        }
        // pass along all hits to the consumers
        for (int i = 0; i < count; ++i)
        {
            JsonObject msg = array.getJsonObject(i);
            Boolean cont = this.dataConsumer.apply(msg);
            if ((null == cont) || (!cont))
            {
                // the user returning false signals to end the processing.
                return null;
            }
        }
        // the last hit's sort array contains the data to be used as
        // "search_after" in the next query.
        var ret = Json.createArrayBuilder();
        array.getJsonObject(count - 1).getJsonArray(SORT).forEach(ret::add);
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
                new BufferedReader(
                    new InputStreamReader(body, StandardCharsets.UTF_8))
                        .lines()
                        .forEach(LOGGER::warning);
            }
            throw new RuntimeException("Query failed."); //$NON-NLS-1$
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
