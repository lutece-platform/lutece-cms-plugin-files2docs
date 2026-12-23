/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.files2docs.business;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.plugin.PluginService;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * Business tests of the mapping and of its attributes.
 */
public class MappingBusinessTest extends LuteceTestCase
{
    private static final String PLUGIN_NAME = "files2docs";
    private static final String CODE = "f2dtest";
    private static final String DESCRIPTION1 = "Description 1";
    private static final String DESCRIPTION2 = "Description 2";
    private static final String TITLE = "Title";
    private static final String SUMMARY = "Summary";
    private static final int ID_DOCUMENT_ATTRIBUTE1 = 9101;
    private static final String FORMAT1 = "dd/MM/yyyy";
    private static final String FORMAT2 = "yyyy-MM-dd";
    private static final String CODE_PREFIX_CONCURRENT = "f2dcc";
    private static final int ID_DOCUMENT_ATTRIBUTE_CONCURRENT = 9201;
    private static final int THREADS = 8;

    /**
     * Creates, reads, updates and removes a mapping.
     */
    @Test
    public void testMapping( )
    {
        Plugin plugin = PluginService.getPlugin( PLUGIN_NAME );
        Mapping mapping = new Mapping( );
        mapping.setDocumentTypeCode( CODE );
        mapping.setDescription( DESCRIPTION1 );

        MappingHome.create( mapping, plugin );
        Mapping stored = MappingHome.findByPrimaryKey( mapping.getId( ), plugin );
        assertNotNull( stored );
        assertEquals( CODE, stored.getDocumentTypeCode( ) );
        assertEquals( DESCRIPTION1, stored.getDescription( ) );
        assertEquals( mapping.getId( ), MappingHome.findByDocumentTypeCode( CODE, plugin ).getId( ) );

        mapping.setDescription( DESCRIPTION2 );
        mapping.setTitle( TITLE );
        mapping.setSummary( SUMMARY );
        MappingHome.update( mapping, plugin );
        stored = MappingHome.findByPrimaryKey( mapping.getId( ), plugin );
        assertEquals( DESCRIPTION2, stored.getDescription( ) );
        assertEquals( TITLE, stored.getTitle( ) );
        assertEquals( SUMMARY, stored.getSummary( ) );
        assertTrue( MappingHome.findAllMapping( plugin ).stream( ).anyMatch( m -> m.getId( ) == mapping.getId( ) ) );

        MappingHome.remove( mapping.getId( ), plugin );
        assertNull( MappingHome.findByPrimaryKey( mapping.getId( ), plugin ) );
        assertNull( MappingHome.findByDocumentTypeCode( CODE, plugin ) );
    }

    /**
     * Creates, reads, updates and removes the attributes of a mapping.
     */
    @Test
    public void testAttribute( )
    {
        Plugin plugin = PluginService.getPlugin( PLUGIN_NAME );
        Mapping mapping = new Mapping( );
        mapping.setDocumentTypeCode( CODE );
        mapping.setDescription( DESCRIPTION1 );
        MappingHome.create( mapping, plugin );

        Attribute attribute = new Attribute( );
        attribute.setMappingId( mapping.getId( ) );
        attribute.setDocumentAttributeId( ID_DOCUMENT_ATTRIBUTE1 );
        attribute.setFormat( FORMAT1 );
        AttributeHome.create( attribute, plugin );

        Collection<Attribute> attributes = AttributeHome.findByMapping( mapping.getId( ), plugin );
        assertEquals( 1, attributes.size( ) );
        Attribute stored = attributes.iterator( ).next( );
        assertEquals( ID_DOCUMENT_ATTRIBUTE1, stored.getDocumentAttributeId( ) );
        assertEquals( FORMAT1, stored.getFormat( ) );
        assertEquals( stored.getId( ), AttributeHome.findByPrimaryKey( stored.getId( ), plugin ).getId( ) );
        assertEquals( stored.getId( ), AttributeHome.findByDocumentAttribute( ID_DOCUMENT_ATTRIBUTE1, plugin ).getId( ) );

        stored.setFormat( FORMAT2 );
        AttributeHome.update( stored, plugin );
        Attribute updated = AttributeHome.findByPrimaryKey( stored.getId( ), plugin );
        assertEquals( FORMAT2, updated.getFormat( ) );

        AttributeHome.removeByMapping( mapping.getId( ), plugin );
        assertTrue( AttributeHome.findByMapping( mapping.getId( ), plugin ).isEmpty( ) );
        MappingHome.remove( mapping.getId( ), plugin );
    }

    /**
     * Two successive creations get two different increasing identifiers given by the database, and each object reads back
     * by its identifier.
     */
    @Test
    public void testGeneratedIdentifiers( )
    {
        Plugin plugin = PluginService.getPlugin( PLUGIN_NAME );
        Mapping mapping1 = createMapping( CODE + "1", plugin );
        Mapping mapping2 = createMapping( CODE + "2", plugin );
        assertTrue( mapping2.getId( ) > mapping1.getId( ) );
        assertEquals( CODE + "1", MappingHome.findByPrimaryKey( mapping1.getId( ), plugin ).getDocumentTypeCode( ) );
        assertEquals( CODE + "2", MappingHome.findByPrimaryKey( mapping2.getId( ), plugin ).getDocumentTypeCode( ) );

        Attribute attribute1 = createAttribute( mapping1.getId( ), plugin );
        Attribute attribute2 = createAttribute( mapping1.getId( ), plugin );
        assertTrue( attribute2.getId( ) > attribute1.getId( ) );
        assertEquals( mapping1.getId( ), AttributeHome.findByPrimaryKey( attribute1.getId( ), plugin ).getMappingId( ) );
        assertEquals( mapping1.getId( ), AttributeHome.findByPrimaryKey( attribute2.getId( ), plugin ).getMappingId( ) );

        AttributeHome.removeByMapping( mapping1.getId( ), plugin );
        MappingHome.remove( mapping1.getId( ), plugin );
        MappingHome.remove( mapping2.getId( ), plugin );
    }

    /**
     * Mappings and attributes created at the same time by several threads all get distinct identifiers, without error.
     *
     * @throws Exception
     *             if a thread fails
     */
    @Test
    public void testConcurrentCreations( ) throws Exception
    {
        Plugin plugin = PluginService.getPlugin( PLUGIN_NAME );
        Mapping parent = createMapping( CODE_PREFIX_CONCURRENT, plugin );
        ExecutorService executor = Executors.newFixedThreadPool( THREADS );
        CountDownLatch start = new CountDownLatch( 1 );
        List<Future<int[]>> futures = new ArrayList<>( );

        try
        {
            for ( int i = 0; i < THREADS; i++ )
            {
                String strCode = CODE_PREFIX_CONCURRENT + i;
                Callable<int[]> task = ( ) -> {
                    start.await( );
                    Mapping mapping = createMapping( strCode, plugin );
                    Attribute attribute = createAttribute( parent.getId( ), plugin );
                    return new int [ ] {
                            mapping.getId( ), attribute.getId( )
                    };
                };
                futures.add( executor.submit( task ) );
            }
            start.countDown( );

            Set<Integer> setMappingIds = new HashSet<>( );
            Set<Integer> setAttributeIds = new HashSet<>( );
            for ( Future<int[]> future : futures )
            {
                int [ ] ids = future.get( 60, TimeUnit.SECONDS );
                assertTrue( setMappingIds.add( ids [0] ) );
                assertTrue( setAttributeIds.add( ids [1] ) );
                assertNotNull( MappingHome.findByPrimaryKey( ids [0], plugin ) );
                assertNotNull( AttributeHome.findByPrimaryKey( ids [1], plugin ) );
            }
            assertEquals( THREADS, AttributeHome.findByMapping( parent.getId( ), plugin ).size( ) );

            for ( int nMappingId : setMappingIds )
            {
                MappingHome.remove( nMappingId, plugin );
            }
        }
        finally
        {
            executor.shutdownNow( );
            AttributeHome.removeByMapping( parent.getId( ), plugin );
            MappingHome.remove( parent.getId( ), plugin );
        }
    }

    private static Mapping createMapping( String strCode, Plugin plugin )
    {
        Mapping mapping = new Mapping( );
        mapping.setDocumentTypeCode( strCode );
        mapping.setDescription( DESCRIPTION1 );
        MappingHome.create( mapping, plugin );

        return mapping;
    }

    private static Attribute createAttribute( int nMappingId, Plugin plugin )
    {
        Attribute attribute = new Attribute( );
        attribute.setMappingId( nMappingId );
        attribute.setDocumentAttributeId( ID_DOCUMENT_ATTRIBUTE_CONCURRENT );
        AttributeHome.create( attribute, plugin );

        return attribute;
    }
}
